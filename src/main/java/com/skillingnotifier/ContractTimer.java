package com.skillingnotifier;

import java.util.Optional;

/** Estimates completion only from matching, healthy, saved Guild patch observations. */
final class ContractTimer
{
    static final class Prediction
    {
        final String crop;
        final boolean healthCheckRequired;
        final long readyAt;
        final boolean observedReady;

        Prediction(String crop, boolean healthCheckRequired, long readyAt, boolean observedReady)
        {
            this.crop = crop;
            this.healthCheckRequired = healthCheckRequired;
            this.readyAt = readyAt;
            this.observedReady = observedReady;
        }

        boolean ready(long now)
        {
            return readyAt <= now;
        }
    }

    private final ContractCatalog catalog;

    ContractTimer(ContractCatalog catalog)
    {
        this.catalog = catalog;
    }

    Optional<Prediction> predict(int contractItem, String patch, String saved, long now,
                                 Integer precisionMinutes, Integer offsetMinutes)
    {
        if (saved == null)
        {
            return Optional.empty();
        }
        String[] parts = saved.split(":", -1);
        if (parts.length != 2)
        {
            return Optional.empty();
        }
        try
        {
            int value = Integer.parseInt(parts[0]);
            long observedAt = Long.parseLong(parts[1]);
            if (observedAt <= 0 || observedAt > now)
            {
                return Optional.empty();
            }
            ContractCatalog.State state = catalog.state(patch, value);
            if (state == null || state.itemId != contractItem)
            {
                return Optional.empty();
            }
            // The core tracker excludes a health-checked tree/bush/cactus from
            // completing a new contract. Never treat its regrowing fruit as a health check.
            if ("HARVESTABLE".equals(state.phase))
            {
                return state.healthCheckRequired ? Optional.empty()
                    : Optional.of(new Prediction(state.name, false, observedAt, true));
            }
            if (!"GROWING".equals(state.phase) || state.tickMinutes <= 0
                || state.stage < 0 || state.stage >= state.stages)
            {
                return Optional.empty();
            }
            int remaining = state.stages - 1 - state.stage;
            if (remaining == 0)
            {
                return Optional.of(new Prediction(state.name, state.healthCheckRequired, observedAt, true));
            }
            long interval = state.tickMinutes * 60L;
            long offset = 0;
            if (precisionMinutes != null && offsetMinutes != null && offsetMinutes >= 0
                && (precisionMinutes >= state.tickMinutes || precisionMinutes >= 40))
            {
                offset = (offsetMinutes % state.tickMinutes) * 60L;
            }
            long lastTick = Math.floorDiv(observedAt + offset, interval) * interval - offset;
            return Optional.of(new Prediction(state.name, state.healthCheckRequired,
                lastTick + remaining * interval, false));
        }
        catch (NumberFormatException e)
        {
            return Optional.empty();
        }
    }
}
