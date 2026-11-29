package com.pvpbot.client;

import com.pvpbot.entity.PvpBotEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

/** Draws the bot as a player with the default Steve skin, wearing its armour. */
public class PvpBotRenderer
        extends HumanoidMobRenderer<PvpBotEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private static final Identifier SKIN =
            Identifier.withDefaultNamespace("textures/entity/player/wide/steve.png");

    public PvpBotRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<HumanoidRenderState>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        ArmorModelSet<HumanoidModel<HumanoidRenderState>> armor = ArmorModelSet.bake(
                ModelLayers.PLAYER_ARMOR, context.getModelSet(),
                part -> new HumanoidModel<HumanoidRenderState>(part));
        addLayer(new HumanoidArmorLayer<>(this, armor, context.getEquipmentRenderer()));
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(PvpBotEntity bot, HumanoidArm arm) {
        InteractionHand hand = arm == bot.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (bot.isUsingItem() && bot.getUsedItemHand() == hand && bot.getUseItem().is(Items.SHIELD)) {
            return HumanoidModel.ArmPose.BLOCK;
        }
        return super.getArmPose(bot, arm);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return SKIN;
    }
}
