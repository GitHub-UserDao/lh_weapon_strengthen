package dev.lhkongyu.lhweaponstrengthen.client.render;

import com.mojang.logging.LogUtils;
import dev.lhkongyu.lhweaponstrengthen.LHWeaponStrengthen;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;

import static dev.lhkongyu.lhweaponstrengthen.client.render.DustCoatingAnimation.ANIMATION_TICKS;

/** 按服务端涂抹动作的时间进度采样史诗战斗的 JSON 动画片段。 */
@Mod.EventBusSubscriber(modid = LHWeaponStrengthen.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EpicFightCoatingPose {
    private static final Set<String> UPPER_BODY = Set.of("Torso", "Chest", "Head",
            "Shoulder_R", "Arm_R", "Hand_R", "Tool_R", "Shoulder_L", "Arm_L", "Hand_L", "Tool_L");
    private static Api api;
    private static boolean disabled;

    private EpicFightCoatingPose() {}

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        if (!ModList.get().isLoaded("epicfight")) return;
        event.registerReloadListener((ResourceManagerReloadListener) resources -> {
            for (Clip clip : Clip.values()) {
                clip.animation = null;
                clip.failed = false;
            }
            disabled = false;
        });
    }

    private enum Clip {
        RIGHT("dust_coating"), LEFT("dust_coating_left"),
        RIGHT_FIRST("dust_coating_first_person"), LEFT_FIRST("dust_coating_left_first_person");

        final ResourceLocation file;
        Object animation;
        float duration;
        boolean failed;

        Clip(String name) {
            file = new ResourceLocation(LHWeaponStrengthen.MODID, "animmodels/animations/biped/" + name + ".json");
        }

        // 按需加载，因为史诗战斗会在资源重载时重建骨架。
        Object sample(Object rig, float progress) {
            if (failed) return null;
            try {
                if (animation == null) {
                    var loader = api.loader.newInstance(Minecraft.getInstance().getResourceManager(), file);
                    animation = api.load.invoke(loader, rig);
                    duration = (float) api.duration.invoke(animation);
                    if (!(duration > 0) || !Float.isFinite(duration)) throw new IllegalArgumentException("Invalid clip duration");
                }
                return api.sample.invoke(animation, progress * duration);
            } catch (ReflectiveOperationException | RuntimeException e) {
                failed = true;
                LogUtils.getLogger().warn("Cannot play {}. Reload resources after fixing the clip.", file, e);
                return null;
            }
        }
    }

    public static void apply(Object animator, Object pose, float partialTick) {
        if (disabled || !DustCoatingAnimation.hasActiveCoatings()) return;
        try {
            if (api == null) api = new Api();
            Object patch = api.owner.invoke(animator);
            if (!(api.original.invoke(patch) instanceof Player player)) return;
            var frame = DustCoatingAnimation.frame(player, partialTick);
            if (frame == null || frame.poseWeight() <= 0) return;

            // 即使玩家惯用左手，史诗战斗也会将主手物品绑定到 Tool_R。
            boolean leftWeapon = frame.powderArm() == player.getMainArm();
            Minecraft mc = Minecraft.getInstance();
            boolean first = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Clip clip = first ? (leftWeapon ? Clip.LEFT_FIRST : Clip.RIGHT_FIRST) : (leftWeapon ? Clip.LEFT : Clip.RIGHT);
            Object rig = api.armature.invoke(patch);
            Object sampled = clip.sample(rig, frame.age() / ANIMATION_TICKS);
            if (sampled == null) return;
            api.overlay(pose, sampled, frame.poseWeight());
            api.recordContact(player, rig, pose, leftWeapon ? "Tool_R" : "Tool_L");
        } catch (ReflectiveOperationException | LinkageError e) {
            disabled = true;
            LogUtils.getLogger().warn("Epic Fight coating layer unavailable", e);
        }
    }

    public static boolean isCoating(Object patch) {
        if (api == null || disabled || !DustCoatingAnimation.hasActiveCoatings()) return false;
        try {
            return api.original.invoke(patch) instanceof Player player
                    && DustCoatingAnimation.frame(player, Minecraft.getInstance().getFrameTime()) != null;
        } catch (ReflectiveOperationException e) {
            disabled = true;
            LogUtils.getLogger().warn("Epic Fight coating grips unavailable", e);
            return false;
        }
    }

    // 编译和运行时都允许不安装史诗战斗。
    private static final class Api {
        private final Constructor<?> loader;
        private final Method owner, original, armature, load, duration, sample;
        private final Method transforms, get, put, rotation, interpolate, find, bind;
        private final Field x, y, z;

        Api() throws ReflectiveOperationException {
            var animator = Class.forName("yesman.epicfight.api.client.animation.ClientAnimator");
            var pose = Class.forName("yesman.epicfight.api.animation.Pose");
            var transform = Class.forName("yesman.epicfight.api.animation.JointTransform");
            Class<?> json;
            try {
                json = Class.forName("yesman.epicfight.api.asset.JsonAssetLoader");
            } catch (ClassNotFoundException legacy) {
                json = Class.forName("yesman.epicfight.api.model.JsonModelLoader");
            }
            var rig = Class.forName("yesman.epicfight.api.model.Armature");
            owner = animator.getMethod("getOwner");
            original = owner.getReturnType().getMethod("getOriginal");
            armature = owner.getReturnType().getMethod("getArmature");
            loader = json.getConstructor(ResourceManager.class, ResourceLocation.class);
            load = json.getMethod("loadAnimationClip", rig);
            duration = load.getReturnType().getMethod("getClipTime");
            sample = load.getReturnType().getMethod("getPoseInTime", float.class);
            transforms = pose.getMethod("getJointTransformData");
            get = defaultTransform(pose);
            put = pose.getMethod("putJointData", String.class, transform);
            rotation = transform.getMethod("rotation");
            interpolate = transform.getMethod("interpolate", transform, transform, float.class);
            find = rig.getMethod("searchJointByName", String.class);
            bind = rig.getMethod("getBindedTransformFor", pose, find.getReturnType());
            x = bind.getReturnType().getField("m30");
            y = bind.getReturnType().getField("m31");
            z = bind.getReturnType().getField("m32");
        }

        private static Method defaultTransform(Class<?> pose) throws NoSuchMethodException {
            try {
                return pose.getMethod("orElseEmpty", String.class);
            } catch (NoSuchMethodException legacy) {
                return pose.getMethod("getOrDefaultTransform", String.class);
            }
        }

        void overlay(Object pose, Object sampled, float weight) throws ReflectiveOperationException {
            var tracks = (Map<?, ?>) transforms.invoke(sampled);
            for (String name : UPPER_BODY) {
                Object target = tracks.get(name);
                if (target == null) continue;
                if ("Torso".equals(name)) {
                    // 保留战斗步法，只在腰部以上补偿髋部转动。
                    var root = (Quaternionf) rotation.invoke(get.invoke(pose, "Root"));
                    ((Quaternionf) rotation.invoke(target)).mul(new Quaternionf(root).conjugate());
                }
                if (weight < 1) target = interpolate.invoke(null, get.invoke(pose, name), target, weight);
                put.invoke(pose, name, target);
            }
        }

        void recordContact(Player player, Object rig, Object pose, String powderJoint) throws ReflectiveOperationException {
            Object joint = find.invoke(rig, powderJoint);
            if (joint == null) return;
            Object grip = bind.invoke(rig, pose, joint);
            DustCoatingAnimation.recordContact(player, new Vec3(x.getFloat(grip), y.getFloat(grip), z.getFloat(grip)));
        }
    }
}
