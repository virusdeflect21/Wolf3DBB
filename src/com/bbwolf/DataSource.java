package com.bbwolf;

import java.io.IOException;

/** Abstraction over the platform's file storage (MIDlet resources / desktop files). */
public interface DataSource {
    /** Returns the file contents, or null when the file does not exist. */
    byte[] read(String name) throws IOException;
}
