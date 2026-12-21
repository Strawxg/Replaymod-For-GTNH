package com.gtnh.replaycompat.util;

/** Probe in declaration order. Use the same options for the probe, preview and actual export. */
enum HardwareEncoder {
    NVENC("NVIDIA NVENC", "-c:v h264_nvenc -preset p4 -rc vbr -cq 23 -b:v 0", "yuv420p"),
    AMF("AMD AMF", "-c:v h264_amf -quality balanced -rc cqp -qp_i 21 -qp_p 23 -qp_b 25", "nv12"),
    QSV("Intel QSV", "-c:v h264_qsv -preset medium -global_quality 23", "nv12");

    final String label;
    final String arguments;
    final String pixelFormat;

    HardwareEncoder(String label, String arguments, String pixelFormat) {
        this.label = label;
        this.arguments = arguments;
        this.pixelFormat = pixelFormat;
    }
}
