package domain.usecase.entity;

import domain.model.geometry.Direction;

/** A hit that sends somebody backwards, wherever they or the player look meanwhile, until they run into something. */
class PushBackUseCase {

    private static final int FRAMES = 10;

    private final EntityUseCase pushed;
    private boolean active;
    private Direction towards = Direction.DOWN;
    private int frames;

    /** @param pushed who is sent backwards, not null */
    PushBackUseCase(EntityUseCase pushed) {
        this.pushed = pushed;
    }

    /**
     * @param way   where to, not null
     * @param power how much faster than their own speed, in pixels a frame
     */
    void start(Direction way, int power) {
        pushed.face(way);
        towards = way;
        pushed.speed += power;
        active = true;
    }

    /** @return true while they are being pushed */
    boolean isActive() {
        return active;
    }

    /** One frame of it. */
    void update() {
        pushed.face(towards);
        pushed.checkCollision();
        if (pushed.isBlocked()) {
            stop();
            return;
        }
        pushed.moveForward(towards);
        frames++;
        if (frames == FRAMES) {
            stop();
        }
    }

    private void stop() {
        frames = 0;
        active = false;
        pushed.speed = pushed.defaultSpeed;
    }
}
