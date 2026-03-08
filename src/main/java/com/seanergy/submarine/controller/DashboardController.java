package com.seanergy.submarine.controller;

import com.seanergy.submarine.model.SubmarineStatus;
import com.seanergy.submarine.service.SubmarineSimulatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final SubmarineSimulatorService simulatorService;

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("status", simulatorService.getCurrentStatus());
        return "dashboard";
    }

    @GetMapping(value = "/api/status", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<SubmarineStatus> getStatus() {
        return ResponseEntity.ok(simulatorService.getCurrentStatus());
    }
}
