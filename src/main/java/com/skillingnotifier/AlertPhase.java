package com.skillingnotifier;

/** A reminder is distinct from delivery at readiness. */
enum AlertPhase
{
    EARLY, READY;

    static AlertPhase due(long now, long readyAt, boolean advanceEnabled, int minutes)
    {
        if (readyAt <= now)
        {
            return READY;
        }
        int lead = Math.max(1, Math.min(120, minutes));
        return advanceEnabled && readyAt - now <= lead * 60L ? EARLY : null;
    }

    static long minutesRemaining(long now, long readyAt)
    {
        return Math.max(1, (readyAt - now + 59) / 60);
    }
}
