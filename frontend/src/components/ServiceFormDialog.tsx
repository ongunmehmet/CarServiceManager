import { useEffect, useState } from "react";
import Dialog from "@mui/material/Dialog";
import DialogTitle from "@mui/material/DialogTitle";
import DialogContent from "@mui/material/DialogContent";
import DialogActions from "@mui/material/DialogActions";
import TextField from "@mui/material/TextField";
import MenuItem from "@mui/material/MenuItem";
import Button from "@mui/material/Button";
import Stack from "@mui/material/Stack";
import { createService } from "../api/services";
import { ApiError } from "../api/client";
import type { CarResponse } from "../api/types";
import type { Notify } from "../App";

interface Props {
  open: boolean;
  cars: CarResponse[];
  defaultCarId?: number | null; // filtrede araç seçiliyse önceden doldur
  onClose: () => void;
  onSaved: () => void;
  notify: Notify;
}

export default function ServiceFormDialog({
  open,
  cars,
  defaultCarId,
  onClose,
  onSaved,
  notify,
}: Props) {
  const [carId, setCarId] = useState<number | "">("");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open) {
      setCarId(defaultCarId ?? "");
      setTitle("");
      setDescription("");
    }
  }, [open, defaultCarId]);

  const handleSubmit = async () => {
    if (carId === "") return;
    setSaving(true);
    try {
      await createService({
        title: title.trim(),
        description: description.trim() || undefined,
        carId,
      });
      notify("Servis kaydı eklendi.", "success");
      onSaved();
      onClose();
    } catch (e) {
      const msg = e instanceof ApiError ? e.message : "Servis eklenemedi.";
      notify(msg, "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>Yeni Servis</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ mt: 1 }}>
          <TextField
            select
            label="Araç"
            value={carId}
            onChange={(e) => setCarId(Number(e.target.value))}
            fullWidth
          >
            {cars.map((c) => (
              <MenuItem key={c.id} value={c.id}>
                {c.licensePlate} — {c.brand} {c.model}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            label="Başlık"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            fullWidth
          />
          <TextField
            label="Açıklama (opsiyonel)"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            fullWidth
            multiline
            minRows={2}
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={saving}>
          Vazgeç
        </Button>
        <Button
          onClick={handleSubmit}
          variant="contained"
          disabled={carId === "" || !title.trim() || saving}
        >
          Kaydet
        </Button>
      </DialogActions>
    </Dialog>
  );
}
