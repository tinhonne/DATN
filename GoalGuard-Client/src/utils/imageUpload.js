const formats = [
  { extensions: ['jpg', 'jpeg'], type: 'image/jpeg', signature: [0xff, 0xd8, 0xff] },
  { extensions: ['png'], type: 'image/png', signature: [137, 80, 78, 71, 13, 10, 26, 10] },
  { extensions: ['gif'], type: 'image/gif', signature: [71, 73, 70, 56] },
  { extensions: ['webp'], type: 'image/webp', signature: [82, 73, 70, 70] },
];

export const IMAGE_ACCEPT = formats.map(format => format.type).join(',');

function readHeader(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(new Uint8Array(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsArrayBuffer(file.slice(0, 12));
  });
}

export async function isValidImage(file) {
  const extension = file?.name?.match(/[.]([a-z]+)$/i)?.[1].toLowerCase();
  const format = formats.find(item => item.extensions.includes(extension));
  if (!format || !file.size || file.type !== format.type) return false;

  const header = await readHeader(file);
  if (!format.signature.every((byte, i) => header[i] === byte)) return false;
  if (format.type === 'image/webp' && String.fromCharCode(...header.slice(8, 12)) !== 'WEBP') {
    return false;
  }

  // A matching header alone does not guarantee a decodable image.
  const url = URL.createObjectURL(file);
  try {
    const image = new Image();
    image.src = url;
    await image.decode();
    return true;
  } catch {
    return false;
  } finally {
    URL.revokeObjectURL(url);
  }
}
