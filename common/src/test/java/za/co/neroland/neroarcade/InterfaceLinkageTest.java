package za.co.neroland.neroarcade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * No NeroArcade interface method may be left to a method inherited from Minecraft. On the remapped lines (Fabric below
 * 26.1) Minecraft's method is renamed and the interface's is not, so the call fails with an
 * {@link AbstractMethodError} in the released jar only: a development run and a compile never show it.
 */
class InterfaceLinkageTest {

    @Test
    void noInterfaceMethodReliesOnAMinecraftOne() throws IOException, URISyntaxException {
        Map<String, ClassNode> classes = classes();
        assertTrue(classes.size() > 100, "found only " + classes.size() + " classes");
        Set<String> unlinked = new TreeSet<>();
        for (ClassNode node : List.copyOf(classes.values())) {
            if ((node.access & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT)) == 0) {
                check(node, classes, unlinked);
            }
        }
        assertEquals(Set.of(), unlinked, "give each method a name of its own and implement it");
    }

    private static void check(ClassNode node, Map<String, ClassNode> classes, Set<String> unlinked) {
        Set<String> implemented = new HashSet<>();
        List<String> interfaces = new ArrayList<>();
        String parent = node.name;
        for (ClassNode c = node; c != null; c = find(parent, classes)) {
            collect(c, implemented, null);
            interfaces.addAll(c.interfaces);
            parent = c.superName;
        }
        if (!parent.startsWith("net/minecraft/")) {
            return; // nothing inherited from Minecraft
        }
        Map<String, String> wanted = new HashMap<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < interfaces.size(); i++) {
            ClassNode c = find(interfaces.get(i), classes);
            if (c != null && seen.add(c.name)) {
                collect(c, implemented, wanted);
                interfaces.addAll(c.interfaces);
            }
        }
        wanted.keySet().removeAll(implemented);
        wanted.forEach((method, owner) -> unlinked.add(owner + "." + method + " in " + node.name));
    }

    /** A Neroland class by internal name, a sibling mod's included; null for anyone else's. */
    private static ClassNode find(String name, Map<String, ClassNode> classes) {
        ClassNode known = classes.get(name);
        if (known != null || !name.startsWith("za/co/neroland/")) {
            return known;
        }
        try (InputStream in = InterfaceLinkageTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(in, name);
            ClassNode node = read(in.readAllBytes());
            classes.put(name, node);
            return node;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
        return node;
    }

    private static void collect(ClassNode c, Set<String> implemented, Map<String, String> wanted) {
        for (MethodNode m : c.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0) {
                continue;
            }
            if ((m.access & Opcodes.ACC_ABSTRACT) == 0) {
                implemented.add(m.name + m.desc);
            } else if (wanted != null) {
                wanted.put(m.name + m.desc, c.name);
            }
        }
    }

    /** Every compiled NeroArcade class, by internal name. */
    private static Map<String, ClassNode> classes() throws IOException, URISyntaxException {
        Path root = Path.of(NeroArcadeCommon.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Map<String, ClassNode> classes = new HashMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(f -> f.toString().endsWith(".class")).forEach(f -> {
                try {
                    ClassNode node = read(Files.readAllBytes(f));
                    classes.put(node.name, node);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
        return classes;
    }
}
