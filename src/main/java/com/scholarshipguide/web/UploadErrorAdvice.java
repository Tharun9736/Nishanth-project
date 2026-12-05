package com.scholarshipguide.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

@ControllerAdvice
public class UploadErrorAdvice {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView tooLarge(HttpServletRequest request) {
        if (request.getRequestURI().startsWith("/photo-resizer")) {
            ModelAndView view = new ModelAndView("photo");
            view.addObject("maxKb", 50);
            view.addObject("error", "That file is too large. The limit is 5 MB.");
            return view;
        }
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("message", "Those files are too large. Each file must be under 1 MB.");
        String back = "/scholarships";
        try {
            String referer = request.getHeader("Referer");
            if (referer != null) {
                back = URI.create(referer).getPath();
            }
        } catch (IllegalArgumentException ignored) {
            back = "/scholarships";
        }
        return new ModelAndView("redirect:" + back);
    }
}
