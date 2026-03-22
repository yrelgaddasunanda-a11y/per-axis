/**
 * lib/cloudinary.js — Custom Next.js image loader for Cloudinary CDN.
 * Used by next/image via next.config.js loaderFile setting.
 */
export default function cloudinaryLoader({ src, width, quality }) {
  // If already a full Cloudinary URL, apply transformations
  if (src && src.includes('res.cloudinary.com')) {
    const q = quality || 75
    // Insert transformation params before /upload/
    return src.replace('/upload/', `/upload/w_${width},q_${q},f_auto/`)
  }
  // Peraxis CDN passthrough (no transformation)
  if (src && src.includes('cdn.peraxis.vaddinaveenkumar.dev')) {
    return `${src}?w=${width}&q=${quality || 75}`
  }
  // Fallback — return as-is
  return src || '/images/placeholder.jpg'
}
