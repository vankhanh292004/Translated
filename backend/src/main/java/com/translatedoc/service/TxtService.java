package com.translatedoc.service;

import com.translatedoc.dto.ExtractedContent;
import com.translatedoc.dto.ExtractedContent.Paragraph;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Xử lý file văn bản thuần (.txt).
 */
@Service
public class TxtService {

    public ExtractedContent extractText(InputStream inputStream) throws IOException {
        List<Paragraph> paragraphs = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                paragraphs.add(new Paragraph(line, false, false, 12));
            }
        }

        return new ExtractedContent(paragraphs, "txt");
    }

    public void rebuildFile(List<String> translatedTexts, OutputStream outputStream) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
            for (int i = 0; i < translatedTexts.size(); i++) {
                writer.write(translatedTexts.get(i));
                if (i < translatedTexts.size() - 1) {
                    writer.newLine();
                }
            }
        }
    }
}
