// Decode on this device. Only the code confirmed with Record goes to the API.
window.OccasioQR = {
  async createReader() {
    let native;
    if (window.BarcodeDetector) {
      try {
        const formats = await window.BarcodeDetector.getSupportedFormats();
        if (formats.includes("qr_code")) native = new window.BarcodeDetector({formats: ["qr_code"]});
      } catch { /* Use the bundled decoder if the platform detector is unavailable. */ }
    }
    const canvas = document.createElement("canvas");
    const context = canvas.getContext("2d", {willReadFrequently: true});
    return async source => {
      if (native) {
        try { return (await native.detect(source))[0]?.rawValue || ""; }
        catch { native = null; }
      }
      const width = source.videoWidth || source.naturalWidth;
      const height = source.videoHeight || source.naturalHeight;
      if (!width || !height) return "";
      const scale = Math.min(1, 960 / Math.max(width, height));
      const w = Math.round(width * scale), h = Math.round(height * scale);
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w;
        canvas.height = h;
      }
      context.drawImage(source, 0, 0, w, h);
      return window.jsQR(context.getImageData(0, 0, w, h).data, w, h)?.data || "";
    };
  }
};
