import { useState } from "react";
import Paper from "@mui/material/Paper";
import Box from "@mui/material/Box";
import Typography from "@mui/material/Typography";
import Button from "@mui/material/Button";
import Table from "@mui/material/Table";
import TableHead from "@mui/material/TableHead";
import TableBody from "@mui/material/TableBody";
import TableRow from "@mui/material/TableRow";
import TableCell from "@mui/material/TableCell";
import IconButton from "@mui/material/IconButton";
import CircularProgress from "@mui/material/CircularProgress";
import AddIcon from "@mui/icons-material/Add";
import EditIcon from "@mui/icons-material/Edit";
import CarFormDialog from "./CarFormDialog";
import type { CarResponse } from "../api/types";
import type { Notify } from "../App";

interface Props {
  cars: CarResponse[];
  loading: boolean;
  onReload: () => void;
  notify: Notify;
}

export default function CarsTab({ cars, loading, onReload, notify }: Props) {
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<CarResponse | null>(null);

  const openCreate = () => {
    setEditing(null);
    setDialogOpen(true);
  };
  const openEdit = (car: CarResponse) => {
    setEditing(car);
    setDialogOpen(true);
  };

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Box sx={{ display: "flex", alignItems: "center", mb: 2 }}>
        <Typography variant="h6" sx={{ flexGrow: 1 }}>
          Araçlar
        </Typography>
        <Button startIcon={<AddIcon />} variant="contained" size="small" onClick={openCreate}>
          Yeni Araç
        </Button>
      </Box>

      {loading ? (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      ) : cars.length === 0 ? (
        <Typography color="text.secondary" sx={{ py: 2 }}>
          Henüz araç yok. "Yeni Araç" ile ekleyin.
        </Typography>
      ) : (
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Plaka</TableCell>
              <TableCell>Marka</TableCell>
              <TableCell>Model</TableCell>
              <TableCell align="right">İşlem</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {cars.map((car) => (
              <TableRow key={car.id} hover>
                <TableCell>{car.licensePlate}</TableCell>
                <TableCell>{car.brand}</TableCell>
                <TableCell>{car.model}</TableCell>
                <TableCell align="right">
                  <IconButton size="small" onClick={() => openEdit(car)}>
                    <EditIcon fontSize="small" />
                  </IconButton>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}

      <CarFormDialog
        open={dialogOpen}
        car={editing}
        onClose={() => setDialogOpen(false)}
        onSaved={onReload}
        notify={notify}
      />
    </Paper>
  );
}