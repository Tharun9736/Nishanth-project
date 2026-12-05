package com.scholarshipguide.web;

import com.scholarshipguide.model.ApplicationFile;
import com.scholarshipguide.model.ScholarshipApplication;
import com.scholarshipguide.repo.ApplicationFileRepository;
import com.scholarshipguide.repo.ApplicationRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class FileController {

    private final ApplicationFileRepository files;
    private final ApplicationRepository applications;

    public FileController(ApplicationFileRepository files, ApplicationRepository applications) {
        this.files = files;
        this.applications = applications;
    }

    @GetMapping("/files/{id}")
    public ResponseEntity<byte[]> download(@PathVariable Long id, HttpSession session) {
        ApplicationFile file = files.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        ScholarshipApplication app = applications.findById(file.getApplicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean admin = "ADMIN".equals(session.getAttribute("role"));
        if (!admin && !app.getUserEmail().equals(session.getAttribute("userEmail"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.getFileName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.getData());
    }
}
