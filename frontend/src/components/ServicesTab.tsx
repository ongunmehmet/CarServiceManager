import { useCallback, useEffect, useState } from "react";
import Paper from "@mui/material/Paper";
import Box from "@mui/material/Box";
import Typography from "@mui/material/Typography";
import Button from "@mui/material/Button";
import Table from "@mui/material/Table";
import TableHead from "@mui/material/TableHead";
import TableBody from "@mui/material/TableBody";
import TableRow from "@mui/material/TableRow";
import TableCell from "@mui/material/TableCell";
import TextField from "@mui/material/TextField";
import MenuItem from "@mui/material/MenuItem";
import CircularProgress from "@mui/material/CircularProgress";
import AddIcon from "@mui/icons-material/Add";
import ServiceRow from "./ServiceRow";
import ServiceFormDialog from "./ServiceFormDialog";
import ServiceEditDialog from "./ServiceEditDialog";
import { listServices } from "../api/services";
import { ApiError } from "../api/client";
import { statusMeta } from "../theme";
import type { CarResponse, ServiceResponse, ServiceStatus } from "../api/types";
import type { Notify } from "../App";

interface Props {
  cars: CarResponse[];
  notify: Notify;
}

type StatusFilter = ServiceStatus | "ALL";

export default function ServicesTab({ cars, notify }: Props) {
  const [services, setServices] = useState<ServiceResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [carFilter, setCarFilter] = useState<number | "ALL">("ALL");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("ALL");
  const [titleInput, setTitleInput] = useState("");
  const [titleQuery, setTitleQuery] = useState("");
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<ServiceResponse | null>(null);


  useEffect(() => {
    const t = setTimeout(() => setTitleQuery(titleInput), 350);
    return () => clearTimeout(t);
  }, [titleInput]);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await listServices({
        carId: carFilter === "ALL" ? undefined : carFilter,
        status: statusFilter === "ALL" ? undefined : statusFilter,
        title: titleQuery.trim() || undefined,
      });
      setServices(data.content);
    } catch (e) {
      notify(e instanceof ApiError ? e.message : "Servisler yüklenemedi.", "error");
    } finally {
      setLoading(false);
    }
  }, [carFilter, statusFilter, titleQuery, notify]);


  useEffect(() => {
    load();
  }, [load]);

  const noCars = cars.length === 0;

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Box sx={{ display: "flex", alignItems: "center", gap: 1.5, mb: 2, flexWrap: "wrap" }}>
        <Typography variant="h6" sx={{ flexGrow: 1 }}>
          Servisler
        </Typography>

        <TextField
          size="small"
          label="Başlıkta ara"
          value={titleInput}
          onChange={(e) => setTitleInput(e.target.value)}
          sx={{ minWidth: 180 }}
        />

        <TextField
          select
          size="small"
          label="Araç"
          value={carFilter}
          onChange={(e) => setCarFilter(e.target.value === "ALL" ? "ALL" : Number(e.target.value))}
          sx={{ minWidth: 180 }}
        >
          <MenuItem value="ALL">Tüm araçlar</MenuItem>
          {cars.map((c) => (
            <MenuItem key={c.id} value={c.id}>
              {c.licensePlate}
            </MenuItem>
          ))}
        </TextField>

        <TextField
          select
          size="small"
          label="Durum"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value as StatusFilter)}
          sx={{ minWidth: 150 }}
        >
          <MenuItem value="ALL">Tüm durumlar</MenuItem>
          <MenuItem value="PENDING">{statusMeta.PENDING.label}</MenuItem>
          <MenuItem value="IN_PROGRESS">{statusMeta.IN_PROGRESS.label}</MenuItem>
          <MenuItem value="DONE">{statusMeta.DONE.label}</MenuItem>
        </TextField>

        <Button
          startIcon={<AddIcon />}
          variant="contained"
          size="small"
          disabled={noCars}
          onClick={() => setDialogOpen(true)}
        >
          Yeni Servis
        </Button>
      </Box>

      {noCars && (
        <Typography color="text.secondary" sx={{ mb: 1 }}>
          Önce "Araçlar" sekmesinden bir araç ekleyin.
        </Typography>
      )}

      {loading ? (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      ) : services.length === 0 ? (
        <Typography color="text.secondary" sx={{ py: 2 }}>
          Kayıt bulunamadı.
        </Typography>
      ) : (
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Başlık</TableCell>
              <TableCell>Açıklama</TableCell>
              <TableCell>Araç</TableCell>
              <TableCell>Durum</TableCell>
              <TableCell align="right">İşlem</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {services.map((s) => (
              <ServiceRow
                key={s.id}
                service={s}
                notify={notify}
                onChanged={load}
                onEdit={setEditing}
              />
            ))}
          </TableBody>
        </Table>
      )}

      <ServiceFormDialog
        open={dialogOpen}
        cars={cars}
        defaultCarId={carFilter === "ALL" ? null : carFilter}
        onClose={() => setDialogOpen(false)}
        onSaved={load}
        notify={notify}
      />

      <ServiceEditDialog
        service={editing}
        onClose={() => setEditing(null)}
        onSaved={load}
        notify={notify}
      />
    </Paper>
  );
}