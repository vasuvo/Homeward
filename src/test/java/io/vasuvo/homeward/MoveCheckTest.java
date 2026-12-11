package io.vasuvo.homeward;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MoveCheckTest {

    @Test
    void standingStillIsNotMoving() {
        assertFalse(MoveCheck.movedTooFar(10.5, 64, -3.5, 10.5, 64, -3.5, 0.5));
    }

    @Test
    void smallDriftWithinToleranceIsAllowed() {
        assertFalse(MoveCheck.movedTooFar(0, 64, 0, 0.3, 64, 0.3, 0.5));
    }

    @Test
    void walkingAStepCancels() {
        assertTrue(MoveCheck.movedTooFar(0, 64, 0, 0.6, 64, 0, 0.5));
    }

    @Test
    void jumpingCancels() {
        assertTrue(MoveCheck.movedTooFar(0, 64, 0, 0, 64.6, 0, 0.5));
    }

    @Test
    void exactlyAtToleranceIsAllowed() {
        assertFalse(MoveCheck.movedTooFar(0, 64, 0, 0.5, 64, 0, 0.5));
    }

    @Test
    void zeroToleranceCancelsAnyMovement() {
        assertTrue(MoveCheck.movedTooFar(0, 64, 0, 0.01, 64, 0, 0.0));
    }
}
