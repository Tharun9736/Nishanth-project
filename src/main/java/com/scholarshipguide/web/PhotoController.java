package com.scholarshipguide.web;

import com.scholarshipguide.service.PhotoException;
import com.scholarshipguide.service.PhotoService;
import java.io.IOException;
import java.util.Base64;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class PhotoController {

    private static final int MIN_KB = 5;
    private static final int MAX_KB = 500;
    private static final int MIN_SIDE = 50;
    private static final int MAX_SIDE = 4000;

    private final PhotoService photos;

    public PhotoController(PhotoService photos) {
        this.photos = photos;
    }

    @GetMapping("/photo-resizer")
    public String form(Model model) {
        model.addAttribute("maxKb", 50);
        return "photo";
    }

    @PostMapping("/photo-resizer")
    public String resize(@RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "50") int maxKb,
                         @RequestParam(required = false) Integer width,
                         @RequestParam(required = false) Integer height,
                         Model model) {
        model.addAttribute("maxKb", maxKb);
        model.addAttribute("width", width);
        model.addAttribute("height", height);

        String error = null;
        if (file.isEmpty()) {
            error = "Please choose a photo.";
        } else if (maxKb < MIN_KB || maxKb > MAX_KB) {
            error = "The target size must be between " + MIN_KB + " and " + MAX_KB + " KB.";
        } else if ((width == null) != (height == null)) {
            error = "Enter both width and height, or leave both empty.";
        } else if (width != null && (width < MIN_SIDE || width > MAX_SIDE || height < MIN_SIDE || height > MAX_SIDE)) {
            error = "Width and height must be between " + MIN_SIDE + " and " + MAX_SIDE + " pixels.";
        }

        if (error == null) {
            try {
                PhotoService.Result result = photos.resize(file.getBytes(), maxKb, width, height);
                model.addAttribute("dataUri", "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(result.bytes()));
                model.addAttribute("sizeKb", String.format(Locale.ROOT, "%.1f", result.bytes().length / 1024.0));
                model.addAttribute("outWidth", result.width());
                model.addAttribute("outHeight", result.height());
                model.addAttribute("quality", result.quality());
                model.addAttribute("downloadName", "photo-" + maxKb + "kb.jpg");
            } catch (PhotoException e) {
                error = e.getMessage();
            } catch (IOException e) {
                error = "Could not read that file. Try another photo.";
            }
        }
        model.addAttribute("error", error);
        return "photo";
    }
}
