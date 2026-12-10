import { createSlice, createAsyncThunk } from "@reduxjs/toolkit";
import { adminService } from "../../services/adminService";
export const fetchPermissions = createAsyncThunk(
  "admin/permissions",
  async () => adminService.myPermissions(),
);
export const fetchDashboard = createAsyncThunk(
  "admin/dashboard",
  async (days) => adminService.dashboard(days),
);
const initialState = {
  permissions: [],
  permissionsStatus: "idle",
  dashboard: null,
  dashboardStatus: "idle",
  dashboardRequestId: null,
  error: null,
};
const adminSlice = createSlice({
  name: "admin",
  initialState,
  reducers: {
    clearAdmin: () => ({ ...initialState }),
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchPermissions.pending, (state) => {
        state.permissions = [];
        state.permissionsStatus = "loading";
      })
      .addCase(fetchPermissions.fulfilled, (state, action) => {
        state.permissions = action.payload;
        state.permissionsStatus = "succeeded";
      })
      .addCase(fetchPermissions.rejected, (state) => {
        state.permissions = [];
        state.permissionsStatus = "failed";
      })
      .addCase(fetchDashboard.pending, (state, action) => {
        state.dashboardStatus = "loading";
        state.dashboardRequestId = action.meta.requestId;
        state.error = null;
      })
      .addCase(fetchDashboard.fulfilled, (state, action) => {
        if (state.dashboardRequestId !== action.meta.requestId) return;
        state.dashboard = action.payload;
        state.dashboardStatus = "succeeded";
      })
      .addCase(fetchDashboard.rejected, (state, action) => {
        if (state.dashboardRequestId !== action.meta.requestId) return;
        state.dashboardStatus = "failed";
        state.error = action.error.message;
      });
  },
});
export const { clearAdmin } = adminSlice.actions;
export default adminSlice.reducer;
