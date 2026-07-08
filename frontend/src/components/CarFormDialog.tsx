import { useEffect, useState } from "react";
import Dialog from "@mui/material/Dialog";
import DialogTitle from "@mui/material/DialogTitle";
import DialogContent from "@mui/material/DialogContent";
import DialogActions from "@mui/material/DialogActions";
import TextField from "@mui/material/TextField";
import Button from "@mui/material/Button";
import Stack from "@mui/material/Stack";
import { createCar, updateCar } from "../api/cars";
import { ApiError } from "../api/client";
import type { CarResponse } from "../api/types";
import type { Notify } from "../App";

interface Props {
  open: boolean;
  car: CarResponse | null;
  onClose: () => void;
  onSaved: () => void;
  notify: Notify;
}

export default function CarFormDialog({ open, car, onClose, onSaved, notify }: Props) {
  const [licensePlate, setLicensePlate] = useState("");
  const [brand, setBrand] = useState("");
  const [model, setModel] = useState("");
  const [saving, setSaving] = useState(false);


  useEffect(() => {
    if (open) {
      setLicensePlate(car?.licensePlate ?? "");
      setBrand(car?.brand ?? "");
      setModel(car?.model ?? "");
    }
  }, [open, car]);

  const handleSubmit = async () => {
    setSaving(true);
    try {
      const body = { licensePlate: licensePlate.trim(), brand: brand.trim(), model: model.trim() };
      if (car) {
        await updateCar(car.id, body);
        notify("Araç güncellendi.", "success");
      } else {
        await createCar(body);
        notify("Araç eklendi.", "success");
      }
      onSaved();
      onClose();
    } catch (e) {

      const msg = e instanceof ApiError ? e.message : "Bilinmeyen bir hata oluştu.";
      notify(msg, "error");
    } finally {
      setSaving(false);
    }
  };

  const valid = licensePlate.trim() && brand.trim() && model.trim();

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="xs">
      <DialogTitle>{car ? "Aracı Düzenle" : "Yeni Araç"}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ mt: 1 }}>
          <TextField
            label="Plaka"
            value={licensePlate}
            onChange={(e) => setLicensePlate(e.target.value.toUpperCase())}
            placeholder="34ABC123"
            fullWidth
            autoFocus
          />
          <TextField
            label="Marka"
            value={brand}
            onChange={(e) => setBrand(e.target.value)}
            fullWidth
          />
          <TextField
            label="Model"
            value={model}
            onChange={(e) => setModel(e.target.value)}
            fullWidth
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={saving}>
          Vazgeç
        </Button>
        <Button onClick={handleSubmit} variant="contained" disabled={!valid || saving}>
          Kaydet
        </Button>
      </DialogActions>
    </Dialog>
  );
}