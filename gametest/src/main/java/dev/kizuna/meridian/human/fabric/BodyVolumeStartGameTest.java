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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/**
 * 练身卷的起手门槛：刚登录的生存玩家（默认身体，不开拓、不补元、不歇乏）学了练身卷，
 * 拿上石锁能起手举石锁，站到砂盆前能起手铁砂掌，拿上一桶水能起手平举水桶，空手能起手蛙跳，
 * 面朝一级半格台阶能起手踏阶，空手能起手急踏调息，
 * 过了头几段做功和器械检查还在练。
 */
public final class BodyVolumeStartGameTest {
    private static final String PREFIX = "meridian_basic_techniques:";
    private static final String VOLUME = PREFIX + "body_volume";
    /** 第一段做功在 1 秒、器械每半秒查一次；2 秒后还在练，说明起手后的头几次检查也过了。 */
    private static final int STILL_TRAINING_TICKS = 40;
    /** 蛙跳第 1、4 秒各一跳；4.5 秒后还在练，说明疲劳没回满也跳得了第二跳。 */
    private static final int SECOND_JUMP_TICKS = 90;
    /** 急踏调息第 0.4 秒起急踏六秒；8 秒后还在练，说明新玩家的心撑得住第一轮急踏。 */
    private static final int FIRST_BOUT_TICKS = 160;
    private static final float FACING_SOUTH = 0;

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartStoneLockLift(GameTestHelper context) {
        // 新玩家主手拿一个石锁直接起手；起不了手时把功法库给的拒绝原因写进失败信息。
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HumanTrainingProps.STONE_LOCK_ITEM));
        startAndKeepTraining(context, fixture, "stone_lock_lift", STILL_TRAINING_TICKS);
    }

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartSandPalm(GameTestHelper context) {
        // 砂盆放在人正南一格，人面朝南空手起手。
        context.setBlock(new BlockPos(1, 1, 2), HumanTrainingProps.SAND_BASIN);
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        startAndKeepTraining(context, fixture, "sand_palm", STILL_TRAINING_TICKS);
    }

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartWaterBucketHold(GameTestHelper context) {
        // 新玩家主手拿一桶原版水直接起手。
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        startAndKeepTraining(context, fixture, "water_bucket_hold", STILL_TRAINING_TICKS);
    }

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartFrogJump(GameTestHelper context) {
        // 不要器械，空手平地起手，跳过第二跳还在练。
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        startAndKeepTraining(context, fixture, "frog_jump", SECOND_JUMP_TICKS);
    }

    @GameTest(maxTicks = DEFAULT_TIMEOUT)
    public void freshPlayerCanStartStepUp(GameTestHelper context) {
        // 一块下半砖放在人正南一格当台阶，上方两格空着，人面朝南空手起手。
        context.setBlock(new BlockPos(1, 1, 2), Blocks.STONE_SLAB);
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        startAndKeepTraining(context, fixture, "step_up", STILL_TRAINING_TICKS);
    }

    @GameTest(maxTicks = FIRST_BOUT_TICKS + DEFAULT_TIMEOUT)
    public void freshPlayerCanStartHighKneeBreath(GameTestHelper context) {
        // 不要器械，空手平地起手，第一轮急踏做完还在练。
        var fixture = freshPlayer(context, new BlockPos(1, 1, 1));
        startAndKeepTraining(context, fixture, "high_knee_breath", FIRST_BOUT_TICKS);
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

    private static void startAndKeepTraining(GameTestHelper context, BasicTestPlayer fixture, String path,
            int checkTicks) {
        // 经正式施放入口起手，checkTicks 后功法仍在进行才算过；任何一步失败都先让玩家下线。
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
        context.runAfterDelay(checkTicks, () -> {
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
