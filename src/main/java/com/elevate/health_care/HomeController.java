package com.elevate.health_care;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController()
@RequestMapping("/main")
@RequiredArgsConstructor
public class HomeController {

    private final MessageSource messageSource;


    @GetMapping("/hello")
//    @PostAuthorize("permitAll()")
    public ResponseEntity<BaseResponseBody<String>> hello(Locale locale) {
        return BaseResponseBody.Success.<String>builder()
                .code(200)
                .status(HttpStatus.OK)
                .data(messageSource.getMessage(MessageKeys.HOME_HELLO,null, locale))
                .message(messageSource.getMessage(MessageKeys.HOME_HELLO,null, locale))
                .toResponseEntity();
    }

}
