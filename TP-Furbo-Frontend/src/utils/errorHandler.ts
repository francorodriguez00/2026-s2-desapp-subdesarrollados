export function getErrorMessage(err: any): string {
  if (typeof err === 'string') return err;
  if (!err) return 'Error desconocido';
  if (err.response?.data) {
    const data = err.response.data;
    if (typeof data === 'string') return data;
    if (typeof data === 'object') {
      if (data.message) return data.message;
      if (data.error) return data.error;
      if (Array.isArray(data.details) && data.details.length > 0) {
        return data.details.join(', ');
      }
    }
  }
  if (err.message) return err.message;
  return 'Error al procesar la solicitud';
}
