package com.drive.drive.extraction;

import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/items/{id}/text")
@RequiredArgsConstructor
public class ExtractionController {

    private final ExtractionService extractionService;

    // the status, and the text once it's ready
    @GetMapping
    public ExtractionResponse text(@CurrentUserId Long userId, @PathVariable Long id) {
        return extractionService.textOf(userId, id);
    }

    // 202 Accepted: the work is queued, not done yet
    @PostMapping("/extract")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ExtractionResponse extractAgain(@CurrentUserId Long userId, @PathVariable Long id,
                                           @RequestParam(required = false) String language) {
        return extractionService.requestAgain(userId, id, language);
    }
}
