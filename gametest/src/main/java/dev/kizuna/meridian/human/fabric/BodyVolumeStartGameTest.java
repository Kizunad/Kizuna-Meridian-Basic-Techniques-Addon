package dev.kizuna.meridian.human.fabric;

import static dev.kizuna.meridian.human.fabric.BasicGameTestTicks.DEFAULT_TIMEOUT;

import dev.kizuna.meridian.technique.fabric.TechniqueFabric;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.CastRequest;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.HorizontalDirection;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.TechniqueFailure;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.TechniqueReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/**
 * 练身卷的起手门槛：刚登录的生存玩家（默认身体，不开拓、不补元、不歇乏）学了练身卷，
 * 拿上石锁能起手举石锁，站到砂盆前能起手铁砂掌，过了第一段做功和器械检查还在练。
 */
public final class BodyVolumeStartGameTest {
    private static final String PREFIX = "meridian_basic_techniques:";
    private static final String VOLUME = PREFIX + "body_volume";
    /** 第一段做功在 1 秒、器械每半秒查一次；2 秒后还在练，说明起手后的头几次检查也过了。 */
    private static final int STILL_TRAINING_TICKS = 40;
    private static final float FACING_SOUTH = 0;

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartStoneLockLift(GameTestHelper context) {
        // 新玩家主手拿一个石锁直接起手；起不了手时把功法库给的拒绝原因写进失败信息。
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HumanTrainingProps.STONE_LOCK_ITEM));
        startAndKeepTraining(context, fixture, "stone_lock_lift");
    }

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartSandPalm(GameTestHelper context) {
        // 砂盆放在人正南一格，人面朝南空手起手。
        context.setBlock(new BlockPos(1, 1, 2), HumanTrainingProps.SAND_BASIN);
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        startAndKeepTraining(context, fixture, "sand_palm");
    }

    private static BasicTestPlayer freshPlayer(GameTestHelper context, BlockPos feet) {
        // 正式登录出来的身体原样使用，只改成生存模式、站到器械旁边、学会练身卷。
        var fixture = new BasicTestPlayer(context);
        try {
            fixture.player.setGameMode(GameType.SURVIVAL);
            Vec3 at = Vec3.atBottomCenterOf(context.absolutePos(feet));
            fixture.player.snapTo(at.x, at.y, at.z, FACING_SOUTH, 0);
            TechniqueFabric.service().learn(fixture.player.getUUID(), VOLUME);
            return fixture;
        } catch (RuntimeException | Error failure) {
            fixture.close();
            throw failure;
        }
    }

    private static void startAndKeepTraining(GameTestHelper context, BasicTestPlayer fixture, String path) {
        // 经正式施放入口起手，2 秒后功法仍在进行才算过；任何一步失败都先让玩家下线。
        try {
            var request = CastRequest.newBuilder()
                    .setBodyId(fixture.player.getStringUUID())
                    .setTechnique(TechniqueReference.newBuilder().setId(PREFIX + path).setVersion(1))
                    .setCastId(UUID.randomUUID().toString())
                    .setDirection(HorizontalDirection.newBuilder().setX(0).setZ(0))
                    .build();
            var outcome = TechniqueFabric.service().cast(fixture.player.getUUID(), request);
            context.assertTrue(outcome.getFailure() == TechniqueFailure.TECHNIQUE_FAILURE_UNSPECIFIED,
                    "新玩家起不了手：" + path + "，" + outcome);
        } catch (RuntimeException | Error failure) {
            fixture.close();
            throw failure;
        }
        context.runAfterDelay(STILL_TRAINING_TICKS, () -> {
            try {
                context.assertTrue(TechniqueFabric.service().castWindow(fixture.player.getUUID()).isPresent(),
                        "新玩家起手后没练下去：" + path);
            } finally {
                fixture.close();
            }
            context.succeed();
        });
    }
}
