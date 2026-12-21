package TSE.GT.results.usecases.getresults.http;

import TSE.GT.results.core.moduleapi.ResultLineSummary;
import TSE.GT.results.usecases.getresults.core.GetResultsHandler;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/public/elections/{electionId}/results")
public class GetResultsEndpoint {
    private final GetResultsHandler handler;
    private final ResultsPdfRenderer pdfRenderer;
    public GetResultsEndpoint(GetResultsHandler handler, ResultsPdfRenderer pdfRenderer) {
        this.handler = handler;
        this.pdfRenderer = pdfRenderer;
    }

    @GetMapping("/preliminary")
    public List<ResultLineSummary> preliminaryResults(@PathVariable UUID electionId) {
        return handler.preliminaryResults(electionId);
    }

    @GetMapping(value = "/final", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ResultLineSummary> finalResults(@PathVariable UUID electionId) {
        return handler.finalResults(electionId);
    }

    @GetMapping(value = "/final", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> finalResultsPdf(@PathVariable UUID electionId) {
        byte[] pdf = pdfRenderer.render(electionId, handler.finalResults(electionId));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"election-" + electionId + "-results.pdf\"")
                .body(pdf);
    }
}
