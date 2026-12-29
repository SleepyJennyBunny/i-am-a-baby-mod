package com.iamababymod.compat;

import net.minecraft.world.InteractionResult;

public enum ItemInteractionResult {
    SUCCESS(InteractionResult.SUCCESS), CONSUME(InteractionResult.CONSUME), FAIL(InteractionResult.FAIL),
    /** Предмет ничего не сделал: дальше блок пробует «просто ПКМ». */
    PASS_TO_DEFAULT_BLOCK_INTERACTION(InteractionResult.PASS),
    SKIP_DEFAULT_BLOCK_INTERACTION(InteractionResult.PASS);

    private final InteractionResult result;

    ItemInteractionResult(InteractionResult result) {
        this.result = result;
    }

    public InteractionResult result() {
        return result;
    }

    public static ItemInteractionResult sidedSuccess(boolean client) {
        return client ? SUCCESS : CONSUME;
    }
}
