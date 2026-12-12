package com.college.canteen.controller;

import com.college.canteen.dto.SmsLogResponse;
import com.college.canteen.service.MessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // GET /messages/my  -> the SMS messages received by the logged-in customer
    @GetMapping("/my")
    public ResponseEntity<List<SmsLogResponse>> getMyMessages(Authentication authentication) {
        return ResponseEntity.ok(messageService.getMyMessages(authentication.getName()));
    }
}
