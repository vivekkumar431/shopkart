import {
    createSlice,
    createAsyncThunk,
} from "@reduxjs/toolkit";

import { advancedService } from "../../services/advancedService";

export const fetchNotifications = createAsyncThunk(
    "notifications/fetch",
    async () => {
        const [items, unread] = await Promise.all([
            advancedService.notifications(),
            advancedService.unreadCount(),
        ]);

        return {
            items,
            unreadCount: unread.count,
        };
    }
);

export const fetchUnreadCount = createAsyncThunk(
    "notifications/count",
    async () => advancedService.unreadCount()
);

const initialState = {
    items: [],
    unreadCount: 0,
    status: "idle",
    requestId: null,
};

const slice = createSlice({
    name: "notifications",

    initialState,

    reducers: {
        clearNotifications: () => ({ ...initialState }),
    },

    extraReducers: (builder) => {
        builder
            .addCase(fetchNotifications.pending, (state, action) => {
                state.status = "loading";
                state.requestId = action.meta.requestId;
            })

            .addCase(fetchNotifications.fulfilled, (state, action) => {
                if (state.requestId !== action.meta.requestId) return;

                state.items = action.payload.items;
                state.unreadCount = action.payload.unreadCount;
                state.status = "succeeded";
            })

            .addCase(fetchNotifications.rejected, (state, action) => {
                if (state.requestId !== action.meta.requestId) return;

                state.status = "failed";
            })

            .addCase(fetchUnreadCount.fulfilled, (state, action) => {
                state.unreadCount = action.payload.count;
            });
    },
});

export const { clearNotifications } = slice.actions;

export default slice.reducer;