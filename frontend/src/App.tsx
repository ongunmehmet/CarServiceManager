import { useCallback, useEffect, useState } from "react";
import AppBar from "@mui/material/AppBar";
import Toolbar from "@mui/material/Toolbar";
import Typography from "@mui/material/Typography";
import Container from "@mui/material/Container";
import Tabs from "@mui/material/Tabs";
import Tab from "@mui/material/Tab";
import Box from "@mui/material/Box";
import Snackbar from "@mui/material/Snackbar";
import Alert from "@mui/material/Alert";
import type { AlertColor } from "@mui/material/Alert";
import DirectionsCarIcon from "@mui/icons-material/DirectionsCar";
import BuildIcon from "@mui/icons-material/Build";
import CarsTab from "./components/CarsTab";
import ServicesTab from "./components/ServicesTab";
import { listCars } from "./api/cars";
import { ApiError } from "./api/client";
import type { CarResponse } from "./api/types";

interface Toast {
  message: string;
  severity: AlertColor;
}

export default function App() {
  const [tab, setTab] = useState(0);
  const [cars, setCars] = useState<CarResponse[]>([]);
  const [carsLoading, setCarsLoading] = useState(false);
  const [toast, setToast] = useState<Toast | null>(null);

  const notify = useCallback((message: string, severity: AlertColor = "info") => {
    setToast({ message, severity });
  }, []);


  const loadCars = useCallback(async () => {
    setCarsLoading(true);
    try {
      const data = await listCars();
      setCars(data.content);
    } catch (e) {
      notify(e instanceof ApiError ? e.message : "Araçlar yüklenemedi.", "error");
    } finally {
      setCarsLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadCars();
  }, [loadCars]);

  return (
    <>
      <AppBar position="static">
        <Toolbar>
          <DirectionsCarIcon sx={{ mr: 1 }} />
          <Typography variant="h6" component="div">
            Araç Servis Yönetimi
          </Typography>
        </Toolbar>
      </AppBar>

      <Container maxWidth="lg" sx={{ py: 3 }}>
        <Box sx={{ borderBottom: 1, borderColor: "divider", mb: 2 }}>
          <Tabs value={tab} onChange={(_, v) => setTab(v)}>
            <Tab icon={<DirectionsCarIcon />} iconPosition="start" label="Araçlar" />
            <Tab icon={<BuildIcon />} iconPosition="start" label="Servisler" />
          </Tabs>
        </Box>

        {}
        {tab === 0 && (
          <CarsTab
            cars={cars}
            loading={carsLoading}
            onReload={loadCars}
            notify={notify}
          />
        )}
        {tab === 1 && <ServicesTab cars={cars} notify={notify} />}
      </Container>

      <Snackbar
        open={toast !== null}
        autoHideDuration={5000}
        onClose={() => setToast(null)}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
      >
        {toast ? (
          <Alert
            onClose={() => setToast(null)}
            severity={toast.severity}
            variant="filled"
            sx={{ width: "100%" }}
          >
            {toast.message}
          </Alert>
        ) : undefined}
      </Snackbar>
    </>
  );
}

export type Notify = (message: string, severity?: AlertColor) => void;
