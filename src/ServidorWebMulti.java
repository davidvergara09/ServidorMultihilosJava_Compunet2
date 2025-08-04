import java.io.*;
import java.net.*;
import java.util.*;

public final class ServidorWebMulti {
    public static void main(String argv[]) throws Exception {
        {
            int puerto = 6789;

            //Estableciendo el socket de escucha
            ServerSocket servidor = new ServerSocket(puerto);
            System.out.println("Servidor conectado");
            while (true) {
                //Escuchando las solicitudes HTTP en un ciclo infinito
                Socket s = servidor.accept();
                // Construye un objeto para procesar el mensaje de solicitud HTTP.
                SolicitudHttp solicitud = new SolicitudHttp(s);
                // Crea un nuevo hilo para procesar la solicitud.
                Thread hilo = new Thread(solicitud);
                // Inicia el hilo.
                hilo.start();
            }

        }
    }
}

final class SolicitudHttp implements Runnable {

        final static String CRLF = "\r\n";
        Socket socket;

        public SolicitudHttp(Socket socket) throws Exception {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                proceseSolicitud();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void proceseSolicitud() throws Exception {
            // Referencia al stream de salida del socket.
            DataOutputStream os = new DataOutputStream(socket.getOutputStream());

            // Referencia y filtros (InputStreamReader y BufferedReader) para el stream de entrada.
            BufferedReader br = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // Recoge la linea de solicitud HTTP del mensaje.
            String lineaDeSolicitud = br.readLine();

            // Muestra la linea de solicitud en la pantalla.
            System.out.println();
            System.out.println(lineaDeSolicitud);

            // Recoge y muestra las lineas de header.
            String lineaDelHeader = null;
            while ((lineaDelHeader = br.readLine()) != null && !lineaDelHeader.isEmpty()) {
                System.out.println(lineaDelHeader);
            }

            // Extrae el nombre del archivo de la linea de solicitud.
            StringTokenizer partesLinea = new StringTokenizer(lineaDeSolicitud);
            partesLinea.nextToken(); // "salta" sobre el metodo, se supone que debe ser "GET"
            String nombreArchivo = partesLinea.nextToken();

            // Anexa un "." de tal forma que el archivo solicitado debe estar en el directorio actual.
            nombreArchivo = "." + nombreArchivo;

            // Abre el archivo seleccionado.
            FileInputStream fis = null;
            boolean existeArchivo = true;
            try {
                fis = new FileInputStream(nombreArchivo);
            } catch (FileNotFoundException e) {
                existeArchivo = false;
            }

            // Construye el mensaje de respuesta.
            String lineaDeEstado = null;
            String lineaDeTipoContenido = null;
            String cuerpoMensaje = null;
            if (existeArchivo) {
                lineaDeEstado = "HTTP/1.0 200 OK" + CRLF;
                lineaDeTipoContenido = "Content-type: " + contentType(nombreArchivo) + CRLF;
            } else {
                lineaDeEstado = "HTTP/1.0 404 Not Found" + CRLF;
                lineaDeTipoContenido = "Content-Type: text/html" + CRLF;
                cuerpoMensaje = "<HTML>" +
                        "<HEAD><TITLE>404 Not Found</TITLE></HEAD>" +
                        "<BODY><b>404</b> Not Found</BODY></HTML>";
            }

            //Envia la linea de estado.
            os.writeBytes(lineaDeEstado);
            os.writeBytes(lineaDeTipoContenido);
            os.writeBytes(CRLF);

            if (existeArchivo) {
                enviarBytes(fis, os);
            } else {
                os.writeBytes(cuerpoMensaje);
            }
            // Cierra los streams y el socket.
            os.close();
            br.close();
            socket.close();

        }

    private static void enviarBytes(FileInputStream fis, OutputStream os) throws Exception {
        // Construye un buffer de 1KB para guardar los bytes cuando van hacia el socket.
        byte[] buffer = new byte[1024];
        int bytes = 0;

        // Copia el archivo solicitado hacia el output stream del socket.
        while ((bytes = fis.read(buffer)) != -1) {
            os.write(buffer, 0, bytes);
        }
    }

    private static String contentType(String nombreArchivo) {
        if (nombreArchivo.endsWith(".htm") || nombreArchivo.endsWith(".html")) {
            return "text/html";
        }
        if (nombreArchivo.endsWith(".xml")) {
            return "text/xml";
        }
        if (nombreArchivo.endsWith(".txt")) {
            return "text/txt";
        }
        return "application/octet-stream";
    }
}

