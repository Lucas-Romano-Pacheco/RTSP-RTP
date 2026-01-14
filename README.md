
# Trabalho de Redes 2 – Implementação de Cliente e Servidor de Vídeo com RTSP/RTP

Este projeto implementa um **cliente** e um **servidor** de vídeo utilizando os protocolos **RTSP (Real-Time Streaming Protocol)** e **RTP (Real-time Transport Protocol)**, permitindo a transmissão de arquivos de vídeo no formato **Mjpeg**.

---

## Como usar

### 1) Compilar o código
```bash
javac *.java
```

### 2) Executar o servidor  
Escolha uma porta (por exemplo, **5000**):
```bash
java Server 5000
```

### 3) Executar o cliente  
Apontando para o servidor e o arquivo de vídeo:
```bash
java Client localhost 5000 movie.Mjpeg
```

### 4) Interagir com o player  
Na janela do cliente, utilize os botões:
- **Setup** – Conecta com o servidor  
- **Play** – Inicia a reprodução do vídeo  
- **Pause** – Pausa a reprodução  
- **Teardown** – Encerra a conexão  

---

## Estrutura das Classes

- **`Client`**:  
  - Interface gráfica do player  
  - Envia comandos RTSP (**SETUP**, **PLAY**, **PAUSE**, **TEARDOWN**) ao servidor  

- **`Server`**:  
  - Recebe os comandos RTSP do cliente  
  - Transmite o vídeo empacotado via RTP  

- **`RTPpacket`**:  
  - Responsável por empacotar os frames do vídeo em pacotes RTP para envio pela rede  

- **`VideoStream`**:  
  - Lê os dados do arquivo de vídeo no disco para serem enviados pelo servidor  

---

## Referências

- [RFC 2326 – Real-Time Streaming Protocol (RTSP)](https://datatracker.ietf.org/doc/html/rfc2326)  
- [RFC 1889 – Real-time Transport Protocol (RTP)](https://datatracker.ietf.org/doc/html/rfc1889)
