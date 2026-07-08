import { createTheme } from "@mui/material/styles";
import type { ServiceStatus } from "./api/types";

export const theme = createTheme({
  palette: {
    mode: "light",
    primary: { main: "#1565c0" },
  },
  shape: { borderRadius: 8 },
});


export const statusMeta: Record<
  ServiceStatus,
  { label: string; color: "default" | "warning" | "info" | "success" }
> = {
  PENDING: { label: "Beklemede", color: "warning" },
  IN_PROGRESS: { label: "Devam Ediyor", color: "info" },
  DONE: { label: "Tamamlandı", color: "success" },
};