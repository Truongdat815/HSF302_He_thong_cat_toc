package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentCollectionForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.PaymentRefundForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.PaymentViews;

/** Service contract for recording collections, refunds, and deposit hold settlement. */
public interface PaymentService {
    PaymentViews.AdminPageData getPaymentsPage(Long selectedAppointmentId,
                                               String typeFilter,
                                               String statusFilter,
                                               String methodFilter,
                                               String keyword);

    PaymentViews.AppointmentSummary getAppointmentSummary(Long appointmentId);

    PaymentViews.RecordedResult recordCollection(PaymentCollectionForm form);

    PaymentViews.RecordedResult recordRefund(Long originalPaymentId, PaymentRefundForm form);
}
