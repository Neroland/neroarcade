package za.co.neroland.neroarcade.forge;

//? if >=26.4 {
/*import java.util.Map;
import java.util.function.Function;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

// Forge 26.4 client-registry helpers. 26.4 keeps menu screens, renderers and particle providers in client
// registries; Forge 26.4 freezes them before mods load and fires no register event for them, so each registry is
// opened just long enough to add this mod's entries. Call from {@code FMLClientSetupEvent#enqueueWork}.
final class ForgeClientRegistries {

    private ForgeClientRegistries() {
    }

    @SuppressWarnings("unchecked")
    static <T> void registerClient(Registry<T> registry, Identifier id, T value) {
        MappedRegistry<T> mapped = (MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }

    static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.minecraft.world.inventory.MenuType<? extends M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> ctor) {
        registerClient(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), ctor);
    }

    static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void blockEntityRenderer(
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        registerClient(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }

    static <E extends net.minecraft.world.entity.Entity> void entityRenderer(
            net.minecraft.world.entity.EntityType<? extends E> type,
            net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
        registerClient(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

    // A sprite-backed particle provider. Vanilla's own path for this ({@code ParticleResources.register} with a
    // sprite registration, which NeoForge exposes) is private and Forge 26.4 has no hook, so the sprite set the
    // particle texture reload fills is added to {@code ParticleResources.SPRITE_SETS} by reflection, and the
    // provider also goes into the running engine's lookup (built before mods register anything).
    static <T extends ParticleOptions> void spriteParticle(ParticleType<T> type,
            Function<SpriteSet, ParticleProvider<T>> factory) {
        Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(type);
        ParticleProvider<T> provider =
                factory.apply(spriteSet(ResourceKey.create(ClientRegistries.PARTICLE_PROVIDER, id)));
        registerClient(BuiltInClientRegistries.PARTICLE_PROVIDER, id, provider);
        try {
            java.lang.reflect.Field engineResources =
                    net.minecraft.client.particle.ParticleEngine.class.getDeclaredField("resourceManager");
            engineResources.setAccessible(true);
            Object resources = engineResources.get(net.minecraft.client.Minecraft.getInstance().particleEngine);
            java.lang.reflect.Field providers = ParticleResources.class.getDeclaredField("providers");
            providers.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<ParticleType<?>, ParticleProvider<?>> lookup =
                    (Map<ParticleType<?>, ParticleProvider<?>>) providers.get(resources);
            lookup.putIfAbsent(type, provider);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Could not add the particle provider " + id, e);
        }
    }

    @SuppressWarnings("unchecked")
    private static SpriteSet spriteSet(ResourceKey<ParticleProvider<?>> key) {
        try {
            java.lang.reflect.Field field = ParticleResources.class.getDeclaredField("SPRITE_SETS");
            field.setAccessible(true);
            Map<ResourceKey<ParticleProvider<?>>, Object> sets =
                    (Map<ResourceKey<ParticleProvider<?>>, Object>) field.get(null);
            synchronized (sets) {
                Object set = sets.get(key);
                if (set == null) {
                    java.lang.reflect.Constructor<?> ctor = Class.forName(
                            ParticleResources.class.getName() + "$MutableSpriteSet").getDeclaredConstructor();
                    ctor.setAccessible(true);
                    set = ctor.newInstance();
                    sets.put(key, set);
                }
                return (SpriteSet) set;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Could not create the sprite set for " + key.identifier(), e);
        }
    }
}
*///?}
