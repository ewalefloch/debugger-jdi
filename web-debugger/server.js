const express = require('express');
const app = express();
const http = require('http').createServer(app);
const io = require('socket.io')(http);
const { spawn } = require('child_process');

// Vos chemins (Inch angés)
const jarPath = "C:\\Users\\ewanl\\Documents\\COUR\\M2-2025-2026\\Logiciel\\DebbugJDI\\out\\artifacts\\DebbugJDI_jar\\DebbugJDI.jar";
const prodPath = "C:\\Users\\ewanl\\Documents\\COUR\\M2-2025-2026\\Logiciel\\DebbugJDI\\out\\production\\DebbugJDI";
const classpath = `${jarPath};${prodPath}`;

app.get('/', (req, res) => {
    res.sendFile(__dirname + '/index.html');
});

// Variable globale pour stocker le processus Java
let javaProcess = null;

// Fonction pour lancer ou relancer Java
function launchJava() {
    if (javaProcess) {
        console.log("Arrêt du processus Java en cours...");
        try {
            javaProcess.kill();
        } catch (e) {
            console.error("Erreur kill:", e);
        }
        javaProcess = null;
    }

    console.log("Lancement du processus Java...");
    javaProcess = spawn('java', ['-cp', classpath, 'dbg.JDISimpleDebugger']);

    let buffer = '';

    javaProcess.stdout.on('data', (data) => {
        buffer += data.toString();
        const lines = buffer.split('\n');
        buffer = lines.pop(); 

        lines.forEach(line => {
            line = line.trim();
            if (!line) return;

            if (line.includes("JSON_STATE:{")) {
                const parts = line.split("JSON_STATE:");
                try {
                    const jsonData = JSON.parse(parts[1]);
                    console.log("JAVA STATE:", jsonData);
                    io.emit('state', jsonData);
                } catch (e) {
                    console.error("JSON Error:", e);
                }
            } else{
                console.log("JAVA LOG:", line);
                io.emit('output', line);
            }
            
        });
    });

    javaProcess.stderr.on('data', (data) => {
        console.error(`JAVA ERR: ${data}`);
        io.emit('output', "ERR: " + data);
    });

    javaProcess.on('close', (code) => {
        console.log(`Java process exited with code ${code}`);
        io.emit('output', `--- PROCESSUS TERMINÉ (Code ${code}) ---`);
    });
}

io.on('connection', (socket) => {
    console.log('Client connected');
    
    socket.on('start', () => {
        launchJava();
        socket.emit('restarted'); 
    });

    socket.on('command', (cmd) => {
        if (javaProcess && javaProcess.stdin) {
            console.log("Sending command:", cmd);
            javaProcess.stdin.write(cmd + "\n");
        } else {
            socket.emit('output', "Erreur: Le programme n'est pas lancé. Cliquez sur START.");
        }
    });
});

http.listen(3000, () => {
    console.log('Debugger UI running on http://localhost:3000');
});