package com.scholarshipguide.service;

import com.scholarshipguide.model.Scholarship;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    public static final int MAX_SLOTS = 10;
    public static final int MAX_BYTES = 1_000_000;

    public record Doc(String label, String name, String type, byte[] data) {
    }

    public List<String> slots(Scholarship s) {
        List<String> out = new ArrayList<>();
        if (s.getDocuments() != null) {
            for (String line : s.getDocuments().split("\\R")) {
                String text = line.trim();
                if (text.isEmpty()) {
                    continue;
                }
                if (text.length() > 120) {
                    text = text.substring(0, 120);
                }
                if (!out.contains(text)) {
                    out.add(text);
                }
            }
        }
        return out.size() > MAX_SLOTS ? new ArrayList<>(out.subList(0, MAX_SLOTS)) : out;
    }

    public List<Doc> read(List<String> slots, List<MultipartFile> files) throws IOException {
        List<Doc> docs = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            MultipartFile file = files != null && i < files.size() ? files.get(i) : null;
            if (file == null || file.isEmpty()) {
                throw new IllegalArgumentException("Please upload: " + slots.get(i) + ".");
            }
            String name = clean(file.getOriginalFilename());
            if (file.getSize() > MAX_BYTES) {
                throw new IllegalArgumentException(slots.get(i) + ": " + name
                        + " is larger than 1 MB. Use the Photo resizer to make it smaller.");
            }
            byte[] data = file.getBytes();
            String type = detect(data);
            if (type == null) {
                throw new IllegalArgumentException(slots.get(i) + ": " + name + " is not a JPG, PNG or PDF file.");
            }
            docs.add(new Doc(slots.get(i), name, type, data));
        }
        if (files != null) {
            for (int i = slots.size(); i < files.size(); i++) {
                if (files.get(i) != null && !files.get(i).isEmpty()) {
                    throw new IllegalArgumentException("Too many files for this scholarship.");
                }
            }
        }
        return docs;
    }

    private String detect(byte[] d) {
        if (d.length > 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length > 4 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') {
            return "image/png";
        }
        if (d.length > 4 && d[0] == '%' && d[1] == 'P' && d[2] == 'D' && d[3] == 'F') {
            return "application/pdf";
        }
        return null;
    }

    private String clean(String original) {
        String base = original == null ? "file" : original.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (base.isEmpty()) {
            base = "file";
        }
        return base.length() > 100 ? base.substring(base.length() - 100) : base;
    }
}
