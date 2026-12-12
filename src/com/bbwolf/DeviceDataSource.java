package com.bbwolf;

import java.io.IOException;
import java.io.DataInputStream;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;

/** Local game data; this binary contains no Wolfenstein resource files. */
final class DeviceDataSource implements DataSource {
    private final String base;
    DeviceDataSource(String base) { this.base = base; }

    private FileConnection open(String name) throws IOException {
        return (FileConnection)Connector.open(base + name, Connector.READ);
    }
    boolean has(String name) throws IOException {
        FileConnection f = open(name);
        try { return f.exists() && !f.isDirectory(); }
        finally { f.close(); }
    }
    public byte[] read(String name) throws IOException {
        FileConnection f = open(name);
        try {
            if (!f.exists()) return null;
            long length = f.fileSize();
            if (length <= 0 || length > 8L * 1024 * 1024)
                throw new IOException("Unsupported file size: " + name);
            byte[] data = new byte[(int)length];
            DataInputStream in = f.openDataInputStream();
            try { in.readFully(data); }
            finally { in.close(); }
            return data;
        } finally { f.close(); }
    }

    static Assets load() throws IOException {
        String[] roots = { "file:///store/home/user/Wolf3DBB/",
                           "file:///SDCard/Wolf3DBB/" };
        String[] editions = { "wl6", "wl1" };
        IOException problem = null;
        for (int i = 0; i < roots.length; i++) {
            for (int j = 0; j < editions.length; j++) {
                String ext = editions[j];
                DeviceDataSource s = new DeviceDataSource(roots[i] + ext + "/");
                try {
                    if (s.has("vswap." + ext)) return new Assets(s, ext);
                } catch (IOException e) { problem = e; }
            }
        }
        if (problem != null) throw new IOException("Wolf3DBB data: " + problem.getMessage());
        throw new IOException("Copy your game files and palette.vga into Device Memory/Wolf3DBB/wl1/ (or wl6/).");
    }
}
