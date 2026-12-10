import { createSlice, createAsyncThunk } from "@reduxjs/toolkit";
import { orderService } from "../../services/orderService";
export const loadOrders = createAsyncThunk(
  "order/loadOrders",
  async (params, { rejectWithValue }) => {
    try {
      return await orderService.list(params);
    } catch (error) {
      return rejectWithValue(
        error.response?.data?.message || "Unable to load orders",
      );
    }
  },
);
const initialState = {
  items: [],
  page: 0,
  totalPages: 0,
  loading: false,
  error: null,
  requestId: null,
};
const orderSlice = createSlice({
  name: "order",
  initialState,
  reducers: {
    clearOrders: () => ({ ...initialState }),
  },
  extraReducers: (builder) => {
    builder
      .addCase(loadOrders.pending, (state, action) => {
        state.loading = true;
        state.error = null;
        state.requestId = action.meta.requestId;
      })
      .addCase(loadOrders.fulfilled, (state, action) => {
        if (state.requestId !== action.meta.requestId) {
          return;
        }
        state.loading = false;
        state.items = action.payload.content;
        state.page = action.payload.page;
        state.totalPages = action.payload.totalPages;
      })
      .addCase(loadOrders.rejected, (state, action) => {
        if (state.requestId !== action.meta.requestId) {
          return;
        }
        state.loading = false;
        state.error = action.payload;
      });
  },
});
export const { clearOrders } = orderSlice.actions;
export default orderSlice.reducer;
