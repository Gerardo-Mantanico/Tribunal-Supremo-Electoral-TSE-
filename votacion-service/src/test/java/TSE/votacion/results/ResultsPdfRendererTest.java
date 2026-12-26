package TSE.votacion.results;

import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.results.core.moduleapi.ResultLineSummary;
import TSE.votacion.results.usecases.getresults.http.GetResultsEndpoint;
import TSE.votacion.results.usecases.getresults.http.ResultsPdfRenderer;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ResultsPdfRendererTest {
    private final UUID electionId = UUID.randomUUID();
    private final List<ResultLineSummary> results = List.of(new ResultLineSummary(
            UUID.randomUUID(), electionId, Position.PRESIDENCIA, "NACIONAL", "GT",
            UUID.randomUUID(), "Candidata Demo", "Partido Demo", 123, 150,
            new BigDecimal("82.00")));

    @Test
    void rendersDefinitiveResultsAsPdf() throws Exception {
        byte[] pdf = new ResultsPdfRenderer().render(electionId, results);

        try (var document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            org.junit.jupiter.api.Assertions.assertTrue(text.contains("Resultados definitivos"));
            org.junit.jupiter.api.Assertions.assertTrue(text.contains("Candidata Demo"));
            org.junit.jupiter.api.Assertions.assertTrue(text.contains("82.00%"));
        }
    }

    @Test
    void negotiatesFinalResultsAsJsonOrPdf() throws Exception {
        var handler = mock(TSE.votacion.results.usecases.getresults.core.GetResultsHandler.class);
        when(handler.finalResults(electionId)).thenReturn(results);
        MockMvc mvc = standaloneSetup(new GetResultsEndpoint(handler, new ResultsPdfRenderer())).build();
        String path = "/public/elections/" + electionId + "/results/final";

        mvc.perform(get(path).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].candidateLabel").value("Candidata Demo"));
        mvc.perform(get(path).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"election-" + electionId + "-results.pdf\""))
                .andExpect(result -> org.junit.jupiter.api.Assertions.assertTrue(
                        result.getResponse().getContentAsString().startsWith("%PDF")));
    }
}
