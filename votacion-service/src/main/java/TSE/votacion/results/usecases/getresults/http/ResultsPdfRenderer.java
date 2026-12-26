package TSE.votacion.results.usecases.getresults.http;

import TSE.votacion.results.core.moduleapi.ResultLineSummary;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class ResultsPdfRenderer {
    public byte[] render(UUID electionId, List<ResultLineSummary> results) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            List<String> lines = reportLines(electionId, results);
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDPage page = new PDPage(PDRectangle.LETTER);
            document.addPage(page);
            PDPageContentStream stream = new PDPageContentStream(document, page);
            float y = page.getMediaBox().getHeight() - 50;
            stream.beginText();
            stream.setFont(font, 9);
            stream.setLeading(12);
            stream.newLineAtOffset(45, y);

            for (String line : lines) {
                if (y < 50) {
                    stream.endText();
                    stream.close();
                    page = new PDPage(PDRectangle.LETTER);
                    document.addPage(page);
                    stream = new PDPageContentStream(document, page);
                    y = page.getMediaBox().getHeight() - 50;
                    stream.beginText();
                    stream.setFont(font, 9);
                    stream.setLeading(12);
                    stream.newLineAtOffset(45, y);
                }
                stream.showText(toPdfText(line));
                stream.newLine();
                y -= 12;
            }
            stream.endText();
            stream.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not generate results PDF", ex);
        }
    }

    private List<String> reportLines(UUID electionId, List<ResultLineSummary> results) {
        List<String> lines = new ArrayList<>();
        lines.add("Resultados definitivos");
        lines.add("Eleccion: " + electionId);
        lines.add("");
        lines.add("Cargo | Ambito | Codigo | Candidatura | Partido | Votos | Total | Porcentaje");
        for (ResultLineSummary result : results) {
            String row = "%s | %s | %s | %s | %s | %d | %d | %s%%".formatted(
                    result.position(), result.scope(), result.scopeCode(),
                    result.candidateLabel(), result.partyLabel(), result.votes(),
                    result.totalBallots(), result.percentage());
            lines.addAll(wrap(row, 105));
        }
        return lines;
    }

    private List<String> wrap(String text, int maxLength) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (!line.isEmpty() && line.length() + word.length() + 1 > maxLength) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private String toPdfText(String text) {
        return text.replaceAll("[^\\x20-\\x7E]", "?");
    }
}
