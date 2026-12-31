package com.gtnh.replaycompat.util;

/** Codec options shared by the probe, preview and actual export. */
enum HardwareEncoder {
    NVENC("NVIDIA NVENC", "-c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0", "yuv420p"),
    AMF("AMD AMF", "-c:v h264_amf -quality balanced -rc cqp -qp_i 21 -qp_p 23 -qp_b 25", "nv12"),
    QSV("Intel QSV", "-c:v h264_qsv -preset medium -global_quality 23", "nv12"),
    VIDEOTOOLBOX("Apple VideoToolbox", "-c:v h264_videotoolbox -allow_sw 0 -b:v 20M", "nv12"),
    VAAPI("VA-API", "-c:v h264_vaapi -rc_mode CQP -qp 23", null),
    VAAPI_BITRATE("VA-API", "-c:v h264_vaapi -b:v 20M", null);

    final String label;
    final String arguments;
    final String pixelFormat;

    HardwareEncoder(String label, String arguments, String pixelFormat) {
        this.label = label;
        this.arguments = arguments;
        this.pixelFormat = pixelFormat;
    }
}
