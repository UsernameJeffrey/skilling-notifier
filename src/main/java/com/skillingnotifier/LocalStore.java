package com.skillingnotifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.runelite.client.util.Filepath;

/** Persists private settings and delivery receipts inside the plugin data directory. */
final class LocalStore
{
    private final Filepath directory;

    LocalStore(Filepath directory) throws IOException
    {
        this.directory = directory;
        directory.createDirectories();
    }

    Properties load(String file) throws IOException
    {
        Properties data = new Properties();
        Filepath path = directory.joinSegment(file);
        if (path.exists())
        {
            try (Reader reader = path.openReader())
            {
                data.load(reader);
            }
        }
        return data;
    }

    void save(String file, Properties data) throws IOException
    {
        Filepath temporary = directory.createTempFile("settings-", ".tmp");
        try
        {
            try (Writer writer = temporary.openWriter())
            {
                data.store(writer, "Skilling Notifier - private local data");
            }
            // Replace only after a complete write. Avoid leaving half-written receipt files.
            try
            {
                temporary.moveTo(directory.joinSegment(file), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            }
            catch (java.nio.file.AtomicMoveNotSupportedException e)
            {
                temporary.moveTo(directory.joinSegment(file), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        finally
        {
            temporary.deleteIfExists();
        }
    }
}
