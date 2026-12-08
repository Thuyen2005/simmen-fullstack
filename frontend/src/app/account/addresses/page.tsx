import type { Metadata } from "next";
import { AddressesView } from "@/components/account/addresses-view";

export const metadata: Metadata = {
  title: "Sổ địa chỉ giao hàng",
  description: "Thêm, chỉnh sửa và đặt địa chỉ nhận hàng mặc định tại SIMMEN.",
};

export default function AccountAddressesPage() {
  return <AddressesView />;
}
