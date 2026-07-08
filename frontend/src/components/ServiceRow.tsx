import { useState } from "react";
import TableRow from "@mui/material/TableRow";
import TableCell from "@mui/material/TableCell";
import Chip from "@mui/material/Chip";
import Select from "@mui/material/Select";
import MenuItem from "@mui/material/MenuItem";
import type { SelectChangeEvent } from "@mui/material/Select";
import CircularProgress from "@mui/material/CircularProgress";
import IconButton from "@mui/material/IconButton";
import Typography from "@mui/material/Typography";
import EditIcon from "@mui/icons-material/Edit";
import ConfirmDialog from "./ConfirmDialog";
import { updateService } from "../api/services";
import { ApiError } from "../api/client";
import { statusMeta } from "../theme";
import type { ServiceResponse, ServiceStatus } from "../api/types";
import type { Notify } from "../App";

interface Props {
  service: ServiceResponse;
  notify: Notify;
  onChanged: () => void; // başarılı değişim veya 409 sonrası listeyi tazele
  onEdit: (service: ServiceResponse) => void; // başlık/açıklama düzenleme dialog'unu aç
}

export default function ServiceRow({ service, notify, onChanged, onEdit }: Props) {
  const [saving, setSaving] = useState(false);
  const [pending, setPending] = useState<ServiceStatus | null>(null); // onay bekleyen yeni durum
  const meta = statusMeta[service.status];

  // Dropdown seçenekleri: mevcut durum + izin verilen sonraki durumlar.
  const options: ServiceStatus[] = [service.status, ...service.allowedNextStatuses];

  // Dropdown'dan seçim -> hemen kaydetme, önce onay penceresini aç.
  const handleSelect = (e: SelectChangeEvent) => {
    const next = e.target.value as ServiceStatus;
    if (next !== service.status) setPending(next);
  };

  const confirmAdvance = async () => {
    if (!pending) return;
    setSaving(true);
    try {
      // version'ı geri gönderiyoruz -> backend eskimişse 409 (optimistic lock) döner.
      await updateService(service.id, { status: pending, version: service.version });
      notify(`"${service.title}" -> ${statusMeta[pending].label}`, "success");
      setPending(null);
      onChanged();
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        // stale version ya da araç başına max 2 IN_PROGRESS.
        notify(err.message || "Kayıt değişmiş, liste tazeleniyor.", "warning");
        setPending(null);
        onChanged(); // güncel version'ı çek
      } else {
        const msg = err instanceof ApiError ? err.message : "Durum güncellenemedi.";
        notify(msg, "error");
      }
    } finally {
      setSaving(false);
    }
  };

  // Terminal durum (allowedNextStatuses boş, örn. DONE) -> sadece etiket, değişmez.
  const terminal = service.allowedNextStatuses.length === 0;

  return (
    <>
      <TableRow hover>
        <TableCell>{service.title}</TableCell>
        <TableCell sx={{ maxWidth: 280 }}>
          {service.description ? (
            <Typography variant="body2" noWrap title={service.description}>
              {service.description}
            </Typography>
          ) : (
            <Typography variant="body2" color="text.disabled">
              —
            </Typography>
          )}
        </TableCell>
        <TableCell>{service.carLicensePlate}</TableCell>
        <TableCell>
          {terminal ? (
            <Chip label={meta.label} color={meta.color} size="small" />
          ) : (
            <>
              <Select
                value={service.status}
                onChange={handleSelect}
                size="small"
                disabled={saving}
                renderValue={(v) => (
                  <Chip
                    label={statusMeta[v as ServiceStatus].label}
                    color={statusMeta[v as ServiceStatus].color}
                    size="small"
                  />
                )}
              >
                {options.map((s) => (
                  <MenuItem key={s} value={s}>
                    {s === service.status ? statusMeta[s].label : `→ ${statusMeta[s].label}`}
                  </MenuItem>
                ))}
              </Select>
              {saving && <CircularProgress size={16} sx={{ ml: 1 }} />}
            </>
          )}
        </TableCell>
        <TableCell align="right">
          <IconButton size="small" onClick={() => onEdit(service)} title="Başlık/açıklama düzenle">
            <EditIcon fontSize="small" />
          </IconButton>
        </TableCell>
      </TableRow>

      <ConfirmDialog
        open={pending !== null}
        title="Prosesi ilerlet"
        message={
          pending
            ? `"${service.title}" servisini "${meta.label}" durumundan "${statusMeta[pending].label}" durumuna ilerletmek istiyor musunuz? Bu işlem geri alınamaz.`
            : ""
        }
        loading={saving}
        onConfirm={confirmAdvance}
        onCancel={() => setPending(null)}
      />
    </>
  );
}
