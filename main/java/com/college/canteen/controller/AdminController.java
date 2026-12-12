package com.college.canteen.controller;

import com.college.canteen.dto.DashboardResponse;
import com.college.canteen.dto.SmsLogResponse;
import com.college.canteen.service.DashboardService;
import com.college.canteen.service.MessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final MessageService messageService;

    public AdminController(DashboardService dashboardService, MessageService messageService) {
        this.dashboardService = dashboardService;
        this.messageService = messageService;
    }

    // GET /admin/dashboard  -> counts, sales and top foods (ADMIN only)
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard());
    }

    // GET /admin/sms  -> all dummy SMS messages that were sent (ADMIN only)
    @GetMapping("/sms")
    public ResponseEntity<List<SmsLogResponse>> getSmsLogs() {
        return ResponseEntity.ok(messageService.getAllMessages());
    }
}
