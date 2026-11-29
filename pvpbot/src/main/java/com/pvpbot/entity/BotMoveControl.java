package com.pvpbot.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * Lets the bot move with forward and sideways input like a player does, so
 * knockback still works. When released it behaves like a normal mob (pathfinding).
 */
public class BotMoveControl extends MoveControl {
    private boolean manual;
    private float forwardInput;
    private float sideInput;
    private float groundSpeed;

    public BotMoveControl(Mob mob) {
        super(mob);
    }

    public void drive(float forward, float sideways, float speed) {
        manual = true;
        forwardInput = forward;
        sideInput = sideways;
        groundSpeed = speed;
        operation = Operation.WAIT;
    }

    public void release() {
        if (manual) {
            manual = false;
            mob.setXxa(0.0f);
            mob.setZza(0.0f);
        }
    }

    @Override
    public void tick() {
        if (!manual) {
            super.tick();
            return;
        }
        // setSpeed also overwrites the forward input, so it has to come first.
        mob.setSpeed(groundSpeed);
        mob.setZza(forwardInput);
        mob.setXxa(sideInput);
    }
}
