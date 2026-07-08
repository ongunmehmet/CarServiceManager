import { useEffect, useState } from "react";
import Dialog from "@mui/material/Dialog";
import DialogTitle from "@mui/material/DialogTitle";
import DialogContent from "@mui/material/DialogContent";
import DialogActions from "@mui/material/DialogActions";
import TextField from "@mui/material/TextField";
import Button from "@mui/material/Button";
import Stack from "@mui/material/Stack";
import { updateService } from "../api/services";
import { ApiError } from "../api/client";
import type { ServiceResponse } from "../api/types";
import type { Notify } from "../App";

interface Props {
  service: ServiceResponse | null; // null -> kapalı
  onClose: () => void;
  onSaved: () => void;
  notify: Notify;
}

// Sadece başlık + açıklama düzenler. Durum değişimi satırdaki dropdown+onay ile yapılır.
export default function ServiceEditDialog({ service, onClose, onSaved, notify }: Props) {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (service) {
      setTitle(service.title);
      setDescription(service.description ?? "");
    }
  }, [service]);

  const handleSubmit = async () => {
    if (!service) return;
    setSaving(true);
    try {
      // version'ı geri gönderiyoruz -> başka biri değiştirdiyse 409 (optimistic lock).
      await updateService(service.id, {
        title: title.trim(),
        description: description.trim(),
        version: service.version,
      });
      notify("Servis güncellendi.", "success");
      onSaved();
      onClose();
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        notify(e.message || "Kayıt değişmiş, liste tazeleniyor.", "warning");
        onSaved(); // güncel version'ı çek
        onClose();
      } else {
        notify(e instanceof ApiError ? e.message : "Servis güncellenemedi.", "error");
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={service !== null} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>Servisi Düzenle{service ? ` — ${service.carLicensePlate}` : ""}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ mt: 1 }}>
          <TextField
            label="Başlık"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            fullWidth
            autoFocus
          />
          <TextField
            label="Açıklama"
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
        <Button onClick={handleSubmit} variant="contained" disabled={!title.trim() || saving}>
          Kaydet
        </Button>
      </DialogActions>
    </Dialog>
  );
}
