package com.BarbershopAppointmentBooking.mvc.dto.response;

/** Dữ liệu hiển thị cho trang hồ sơ khách (F04) và menu người dùng ở header. */
public final class CustomerProfileViews {

    private CustomerProfileViews() {
    }

    /** Thông tin trên trang hồ sơ. Số liệu đếm từ bảng appointment. */
    public record Profile(Long customerId, String fullName, String phone, String email,
                          Long favoriteBarberId, String favoriteBarberName, String defaultHairNote,
                          String tierName, long visitCount, long upcomingCount) {

        public String initials() {
            return CustomerProfileViews.initials(fullName);
        }
    }

    /** Một lựa chọn trong danh sách thợ yêu thích. */
    public record BarberOption(Long id, String fullName, String branchName) {

        public String label() {
            return branchName == null ? fullName : fullName + " · " + branchName;
        }
    }

    /** Người đang đăng nhập, dùng cho menu ở header. */
    public record CurrentUser(Long accountId, String fullName, String role) {

        public String initials() {
            return CustomerProfileViews.initials(fullName);
        }
    }

    /** Hai chữ cái đầu: chữ đầu của từ đầu và từ cuối, ví dụ "Nguyễn Hoàng Nam" → "NN". */
    static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "KH";
        }
        String[] words = fullName.trim().split("\\s+");
        String first = words[0].substring(0, 1);
        String last = words.length > 1 ? words[words.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }
}
