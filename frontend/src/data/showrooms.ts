export interface ShowroomLocation {
  id: string;
  city: "Huế" | "Hà Nội" | "TP.HCM" | "Đà Nẵng";
  name: string;
  badge: string;
  address: string;
  hours: string;
  phone: string;
  longitude: number;
  latitude: number;
  services: string[];
  directionsUrl: string;
}

export const SIMMEN_SHOWROOMS: ShowroomLocation[] = [
  {
    id: "hue-flagship",
    city: "Huế",
    name: "SIMMEN Flagship Atelier Huế",
    badge: "Flagship",
    address: "77 Nguyễn Huệ, P. Vĩnh Ninh, TP. Huế",
    hours: "08:30 – 21:30 (Tất cả các ngày)",
    phone: "1900 6868 (Nhánh 1)",
    longitude: 107.5882,
    latitude: 16.4628,
    services: ["Chỉnh sửa chiều dài miễn phí", "Phòng thử đồ VIP", "Đổi trả trực tiếp"],
    directionsUrl: "https://www.google.com/maps/search/?api=1&query=16.4628,107.5882",
  },
  {
    id: "hanoi-trang-tien",
    city: "Hà Nội",
    name: "SIMMEN Boutique Tràng Tiền",
    badge: "Signature",
    address: "42 Tràng Tiền, Q. Hoàn Kiếm, TP. Hà Nội",
    hours: "09:00 – 21:30 (Tất cả các ngày)",
    phone: "1900 6868 (Nhánh 2)",
    longitude: 105.8548,
    latitude: 21.0247,
    services: ["Tư vấn phối Suit & Blazer", "Chỉnh sửa gấu quần lấy ngay", "Đóng gói quà tặng"],
    directionsUrl: "https://www.google.com/maps/search/?api=1&query=21.0247,105.8548",
  },
  {
    id: "hcm-nguyen-hue",
    city: "TP.HCM",
    name: "SIMMEN Flagship Sài Gòn",
    badge: "Signature",
    address: "118 Nguyễn Huệ, P. Bến Nghé, Q. 1, TP.HCM",
    hours: "09:00 – 22:00 (Tất cả các ngày)",
    phone: "1900 6868 (Nhánh 3)",
    longitude: 106.7037,
    latitude: 10.7745,
    services: ["Stylist 1:1 theo lịch hẹn", "Chỉnh sửa vai & tay áo", "Đổi trả tại quầy 30 ngày"],
    directionsUrl: "https://www.google.com/maps/search/?api=1&query=10.7745,106.7037",
  },
  {
    id: "danang-nguyen-van-linh",
    city: "Đà Nẵng",
    name: "SIMMEN Boutique Đà Nẵng",
    badge: "Boutique",
    address: "156 Nguyễn Văn Linh, Q. Thanh Khê, TP. Đà Nẵng",
    hours: "08:30 – 21:30 (Tất cả các ngày)",
    phone: "1900 6868 (Nhánh 4)",
    longitude: 108.2116,
    latitude: 16.0609,
    services: ["Đo thông số chuẩn form Việt", "Đặt giữ size trực tuyến", "Nhận đơn Click & Collect"],
    directionsUrl: "https://www.google.com/maps/search/?api=1&query=16.0609,108.2116",
  },
];
