package com.egalaber.buildbruh.api.fault;

import com.egalaber.buildbruh.api.model.IExceptionInfo;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class BuildBruhExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BuildBruhException.class)
    ResponseEntity<IExceptionInfo> handleConversion(BuildBruhException ex) {
        IExceptionInfo body = new IExceptionInfo(
                IExceptionInfo.KeyEnum.fromValue(ex.getKey()),
                ex.getDescription(),
                ex.getMessage()
        );
        return new ResponseEntity<>(body, new HttpHeaders(), ex.getStatus());
    }
}
