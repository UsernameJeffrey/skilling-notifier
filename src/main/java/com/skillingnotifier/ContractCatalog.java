package com.skillingnotifier;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Immutable lookup data generated from the pinned RuneLite farming tables. */
final class ContractCatalog
{
    static final class State
    {
        final String patch;
        final int itemId;
        final int contractType;
        final String name;
        final String phase;
        final int stage;
        final int stages;
        final int tickMinutes;
        final boolean healthCheckRequired;

        State(String[] row)
        {
            patch = row[0];
            itemId = Integer.parseInt(row[2]);
            contractType = Integer.parseInt(row[3]);
            name = row[4];
            phase = row[5];
            stage = Integer.parseInt(row[6]);
            stages = Integer.parseInt(row[7]);
            tickMinutes = Integer.parseInt(row[8]);
            healthCheckRequired = Boolean.parseBoolean(row[9]);
        }
    }

    private final Map<Integer, State> contracts = new HashMap<>();
    private final Map<String, State> states = new HashMap<>();

    ContractCatalog()
    {
        try (InputStream stream = ContractCatalog.class.getResourceAsStream("/contract-catalog.tsv"))
        {
            if (stream == null)
            {
                throw new IllegalStateException("Farming catalog missing");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)))
            {
                String line;
                while ((line = reader.readLine()) != null)
                {
                    if (line.isEmpty() || line.startsWith("#"))
                    {
                        continue;
                    }
                    String[] row = line.split("\\t", -1);
                    if (row.length != 10)
                    {
                        throw new IllegalStateException("Invalid farming catalog");
                    }
                    State state = new State(row);
                    if (states.put(state.patch + ":" + row[1], state) != null)
                    {
                        throw new IllegalStateException("Duplicate farming state");
                    }
                    if (state.contractType <= 0)
                    {
                        continue;
                    }
                    State previous = contracts.putIfAbsent(state.itemId, state);
                    if (previous != null && previous.contractType != state.contractType)
                    {
                        throw new IllegalStateException("Ambiguous contract item");
                    }
                }
            }
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Failed to load farming catalog", e);
        }
        if (contracts.isEmpty())
        {
            throw new IllegalStateException("Empty farming catalog");
        }
    }

    State contract(int itemId)
    {
        return contracts.get(itemId);
    }

    State state(String patch, int value)
    {
        return states.get(patch + ":" + value);
    }
}
