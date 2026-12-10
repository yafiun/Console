LOCAL_PATH:= $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE:= libconsole
LOCAL_SRC_FILES:= console.c
include $(BUILD_SHARED_LIBRARY)
