package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentCollectionForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentRefundForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.PaymentViews;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.service.PaymentService;
import com.BarbershopAppointmentBooking.mvc.utils.CurrentActorResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class AdminPaymentController {
    private final PaymentService paymentService;
    private final CurrentActorResolver currentActorResolver;

    @GetMapping({"/admin/payments", "/admin/payments.html"})
    public String paymentsPage(@RequestParam(required = false) Long appointmentId,
                               @RequestParam(required = false) String type,
                               @RequestParam(required = false) String status,
                               @RequestParam(required = false) String method,
                               @RequestParam(required = false) String keyword,
                               HttpServletRequest request,
                               HttpSession session,
                               Model model) {
        model.addAttribute("adminDisplayName", currentActorResolver.resolveAdminDisplayName(request, session));

        PaymentViews.AdminPageData pageData;
        Long effectiveAppointmentId = appointmentId;
        try {
            pageData = paymentService.getPaymentsPage(appointmentId, type, status, method, keyword);
        } catch (Tv5ValidationException ex) {
            model.addAttribute("failure", ex.getMessage());
            effectiveAppointmentId = null;
            pageData = paymentService.getPaymentsPage(null, type, status, method, keyword);
        }

        model.addAttribute("pageData", pageData);
        model.addAttribute("selectedAppointmentId", effectiveAppointmentId);
        model.addAttribute("typeFilter", normalizeFilter(type));
        model.addAttribute("statusFilter", normalizeFilter(status));
        model.addAttribute("methodFilter", normalizeFilter(method));
        model.addAttribute("keyword", keyword == null ? "" : keyword.strip());
        model.addAttribute("defaultIdempotencyKey", UUID.randomUUID().toString());
        return "admin/payments";
    }

    @GetMapping("/api/admin/payments/appointments/{appointmentId}/summary")
    @ResponseBody
    public ResponseEntity<?> getAppointmentSummary(@PathVariable Long appointmentId) {
        try {
            return ResponseEntity.ok(paymentService.getAppointmentSummary(appointmentId));
        } catch (Tv5ValidationException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/admin/payments")
    public String recordCollection(@Valid @ModelAttribute("collectionForm") PaymentCollectionForm form,
                                   BindingResult bindingResult,
                                   RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("failure", extractErrorMessage(bindingResult));
            return resolveSafeRedirect(form.getReturnUrl(), form.getAppointmentId());
        }
        try {
            PaymentViews.RecordedResult result = paymentService.recordCollection(form);
            if (result.idempotentReplay()) {
                redirectAttributes.addFlashAttribute("notice",
                        "Giao dịch đã được ghi nhận trước đó (trùng khóa idempotency), giữ nguyên kết quả.");
            } else if (result.holdConfirmedNow()) {
                redirectAttributes.addFlashAttribute("notice",
                        "Đã ghi nhận thanh toán thành công và tự động xác nhận giữ chỗ lịch hẹn (F19).");
            } else {
                redirectAttributes.addFlashAttribute("notice", "Đã ghi nhận thanh toán thành công.");
            }
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("failure", "Không thể lưu giao dịch thanh toán với dữ liệu đã nhập.");
        }
        return resolveSafeRedirect(form.getReturnUrl(), form.getAppointmentId());
    }

    @PostMapping("/admin/payments/{id}/refund")
    public String recordRefund(@PathVariable Long id,
                               @Valid @ModelAttribute("refundForm") PaymentRefundForm form,
                               BindingResult bindingResult,
                               @RequestParam(required = false) Long appointmentId,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("failure", extractErrorMessage(bindingResult));
            return resolveSafeRedirect(form.getReturnUrl(), appointmentId);
        }
        Long targetAppointmentId = appointmentId;
        try {
            PaymentViews.RecordedResult result = paymentService.recordRefund(id, form);
            if (result.payment() != null && result.payment().getAppointmentId() != null) {
                targetAppointmentId = result.payment().getAppointmentId();
            }
            if (result.idempotentReplay()) {
                redirectAttributes.addFlashAttribute("notice",
                        "Giao dịch hoàn tiền đã được ghi nhận trước đó (trùng khóa idempotency).");
            } else {
                redirectAttributes.addFlashAttribute("notice", "Đã ghi nhận hoàn tiền thành công.");
            }
        } catch (Tv5ValidationException ex) {
            redirectAttributes.addFlashAttribute("failure", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("failure", "Không thể lưu giao dịch hoàn tiền với dữ liệu đã nhập.");
        }
        return resolveSafeRedirect(form.getReturnUrl(), targetAppointmentId);
    }

    private String resolveSafeRedirect(String returnUrl, Long appointmentId) {
        if (returnUrl != null) {
            String trimmed = returnUrl.strip();
            if ((trimmed.equals("/admin") || trimmed.startsWith("/admin/"))
                    && !trimmed.contains("//")
                    && !trimmed.contains("://")
                    && !trimmed.contains("\\")
                    && !trimmed.contains("\r")
                    && !trimmed.contains("\n")) {
                return "redirect:" + trimmed;
            }
        }
        if (appointmentId != null) {
            return "redirect:/admin/payments?appointmentId=" + appointmentId;
        }
        return "redirect:/admin/payments";
    }

    private String extractErrorMessage(BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError != null) {
            if (fieldError.isBindingFailure() && "amount".equals(fieldError.getField())) {
                return "Số tiền nhập vào không hợp lệ.";
            }
            if (fieldError.getDefaultMessage() != null && !fieldError.getDefaultMessage().isBlank()) {
                return fieldError.getDefaultMessage();
            }
        }
        ObjectError globalError = bindingResult.getGlobalError();
        if (globalError != null && globalError.getDefaultMessage() != null) {
            return globalError.getDefaultMessage();
        }
        return "Dữ liệu thanh toán không hợp lệ.";
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return "ALL";
        }
        return value.strip().toUpperCase();
    }
}
