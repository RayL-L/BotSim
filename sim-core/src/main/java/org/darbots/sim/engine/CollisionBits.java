package org.darbots.sim.engine;

/**
 * ODE4J collision category bits.
 * Field elements MUST fall within {@link #FIELD_MASK} ({@code 0xF0}) so {@link SimWorld}
 * routes their contacts to {@link org.darbots.sim.field.SimField#handleContacts}.
 */
public final class CollisionBits {
    private CollisionBits() {}

    public static final long FLOOR      = 0x01;
    public static final long WALLS      = 0x02;

    public static final long GAME_PIECE = 0x10;
    public static final long GOAL       = 0x20;
    public static final long STRUCTURE  = 0x40;
    public static final long FIELD_MASK = 0xF0;

    public static final long BOT        = 0x100;
}
