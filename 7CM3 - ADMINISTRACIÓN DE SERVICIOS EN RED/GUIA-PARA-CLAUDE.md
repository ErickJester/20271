# Guía para Claude: cómo se hicieron las prácticas NAT-PAT, SDN y SNMP (7CM3)

Este documento es para un Claude que trabaje en **otra PC** y deba continuar el laboratorio de
Administración de Servicios en Red con el mismo nivel de calidad. Explica **qué se hizo, cómo y por qué**
en tres prácticas, las reglas que el alumno pidió, las trampas que ya se encontraron y cómo armar desde
cero las dos máquinas virtuales que usan SDN y SNMP.

Lee primero las secciones 1 y 2. Las secciones 3 a 5 son el detalle de cada práctica. La sección 6 son
las instrucciones para construir las VMs. La sección 7 es la lista de trampas.

---

## 1. Contexto y reglas del alumno

- Alumno: Frausto Robles Angel, ESCOM/IPN, grupo 7CM3. Profesor: Marco Antonio Tenorio Marrón.
- Las prácticas son en equipo de tres. **La portada de todo reporte lleva los tres integrantes y no lleva
  boleta**: Frausto Robles Angel, Méndez Hernández Cristian, Rodríguez Verdín Sandoval Vanesa.
- El repositorio es un monorepo en la carpeta `20271`. La carpeta de esta materia es
  `7CM3 - ADMINISTRACIÓN DE SERVICIOS EN RED`. Los proyectos de GNS3 viven en `practicas/practica <nombre>/`
  y los reportes en `Primer parcial/Practicas/Practica <NOMBRE>/reporte/`.
- Reglas de trabajo que el alumno pidió y hay que respetar:
  - Responder en español, directo y conciso. Sin preámbulos ni extras.
  - **Código y comandos sin comentarios**, tanto en archivos como en fragmentos de chat.
  - Al cerrar cada tarea, listar los archivos **creados, modificados y eliminados**.
  - **El alumno hace los cables en GNS3 y pulsa Start/Stop.** No hacer acciones de GUI en su GNS3 sin que
    las pida. Se le dice qué hacer y se espera su aviso ("ya están en verde").
  - Copiar el PDF del enunciado junto al `.gns3` de cada práctica.
  - En el reporte **no anotar nada innecesario**: solo lo que pide la práctica y las desviaciones que
    cambian el resultado (por ejemplo un ifIndex distinto o una versión de software distinta). Detalles de
    entorno como relojes desfasados o cargas de la VM no van.
  - Si el alumno decide algo (por ejemplo "déjalo así" ante un faltante), se respeta y no se vuelve a
    proponer.
- Commits: mensaje en español, imperativo, con mayúscula inicial. **Nunca** mencionar a Claude, Anthropic ni
  IA, ni usar `Co-Authored-By`. Antes de `git push` se confirma con el alumno. Los commits se agrupan por
  materia y entregable.
- Credenciales: no usar nunca las credenciales personales del alumno (por ejemplo su cuenta de GNS3). Las
  cuentas de laboratorio de las VMs sí se pueden usar. No escribir contraseñas en archivos del repositorio.

## 2. Método de trabajo (el mismo en las tres prácticas)

1. **Leer el enunciado completo**, no solo el encabezado. Extraer el texto con `pdftotext -layout` y la
   imagen de la topología con `pdfimages -png`. La imagen de la topología se usa tal cual en el reporte, en
   lugar de recrearla en GNS3.
2. **Fijarse en qué cambia el entorno real respecto al enunciado.** Los enunciados asumen versiones y
   números que no siempre coinciden (ifIndex, versión de Zabbix, nombres de menús). Se verifica contra el
   equipo real y se usa el valor real.
3. **Construir el proyecto de GNS3.** Para SNMP se generó el archivo `.gns3` (JSON) a mano con nodos y
   enlaces; para las otras el alumno lo armó. Si GNS3 rechaza el archivo, el error lo dice: en este caso
   `label` con `x`/`y` como texto en lugar de número, y la propiedad `visible` no permitida en un nodo Cloud.
4. **El alumno enciende los nodos.** Mientras tanto no se tocan las consolas.
5. **Configurar por consola.** Los routers Cisco (dynamips) y los VPCS exponen una consola Telnet en
   `127.0.0.1:<puerto>`; el puerto de cada nodo está en el `.gns3` (`console`). Se configura por ahí con un
   ejecutor de Telnet (ver sección 8). Las VMs de VirtualBox se manejan con `VBoxManage guestcontrol`.
6. **Verificar cada paso antes de pasar al siguiente** (interfaces arriba, rutas, ping, servicio activo).
   Una configuración sin verificar produce evidencia falsa.
7. **Tomar la evidencia con salida real**, no inventada (sección 8).
8. **Redactar el reporte en LaTeX** con la misma plantilla que los anteriores y compilarlo.
9. **Revertir cualquier cambio temporal** que se haya hecho solo para facilitar las capturas.
10. **Revisar el PDF visualmente** antes de decir que está listo, y avisar de lo que no coincide con el
    enunciado.

## 3. Práctica NAT-PAT (PAT con colisión de puertos)

**Objetivo:** que dos subredes internas salgan a una IP pública única mediante PAT y comprobar cómo el
router resuelve la colisión de puertos de origen, en TCP y en UDP.

**Topología:** `PC1`, `PC2` (192.168.10.0/24) y `PC3` (192.168.20.0/24) detrás de `R-interno`; `R-interno`
enlaza por 10.0.0.0/30 con `R-borde`, que hace PAT hacia `R-ISP` (200.50.10.0/30). `R-ISP` simula Internet
con `Loopback0 = 8.8.8.8`.

**Cómo se hizo:** se configuraron los tres routers y las PCs (los comandos exactos están en
`Primer parcial/Practicas/Practica NAT-PAT/reporte/Practica-NAT-PAT.tex`). Las piezas clave:

```
ip nat inside source list 1 interface f0/1 overload
access-list 1 permit 192.168.10.0 0.0.0.255
access-list 1 permit 192.168.20.0 0.0.0.255
ip route 192.168.10.0 255.255.255.0 10.0.0.1
ip route 192.168.20.0 255.255.255.0 10.0.0.1
```

Pruebas con VPCS (`-P` protocolo, `-s` puerto de origen, `-p` puerto de destino):

```
PC1> ping 8.8.8.8 -P 6 -s 5000 -p 80 -c 1
PC2> ping 8.8.8.8 -P 6 -s 5000 -p 80 -c 1
R-borde# show ip nat translations
R-borde# clear ip nat translation *
PC3> ping 8.8.8.8 -P 17 -s 5000 -p 53 -c 3
```

**Por qué así:**
- Las rutas estáticas hacia las redes internas en `R-borde` son indispensables: sin ellas las respuestas
  traducidas no tienen camino de regreso.
- Se hacen tres pruebas (orden normal, orden invertido, TCP y UDP juntos) para demostrar que el puerto de
  origen se conserva para **quien abre primero** y que TCP y UDP tienen espacios de puertos independientes.
- El segundo puerto asignado (1027, 1028, 1029) depende de las pruebas previas. Se reporta el valor real.
- El ping UDP marca `timeout` porque el router simulado no contesta; lo que importa es que la traducción
  aparece en la tabla. Eso se explica en el reporte.

## 4. Práctica SDN (Ryu + 3 Open vSwitch)

**Objetivo:** un controlador Ryu administra por OpenFlow 1.3 tres conmutadores Open vSwitch en anillo,
descubre la topología, evita bucles con STP y reconverge cuando cae un enlace.

**Topología:** red de gestión 192.168.100.0/24 con el controlador (VM Ubuntu, 192.168.100.10) y los tres OVS
(.11, .12, .13) unidos por `Switch1`. Red de datos: triángulo entre los tres OVS y un VPCS por OVS
(10.0.0.1, 10.0.0.2, 10.0.0.3/24).

**Requisitos:** los OVS son contenedores Docker de GNS3 (`gns3/openvswitch`). Docker no corre de forma nativa
en Windows, así que se usan con la **GNS3 VM**. La VM del controlador es de VirtualBox (sección 6.1).

**Cómo se hizo:**
- Instalación de Ryu en un entorno virtual con versiones fijadas (`setuptools<58`, `wheel<0.38`,
  `eventlet==0.30.2`); con versiones más nuevas Ryu falla. La interfaz web se copia del repositorio y se
  descarga `d3.v3.min.js` para que no dependa de Internet.
- Arranque: `ryu-manager --observe-links ryu.app.simple_switch_stp_13 ryu.app.gui_topology.gui_topology`.
  La interfaz web queda en `http://192.168.100.10:8080`.
- Configuración de cada OVS (cambia la IP y el `datapath-id`):

```
ip link set eth2 down; ip link set eth3 down
ovs-vsctl set-fail-mode br0 secure
ovs-vsctl --if-exists del-port br0 eth0
ip addr add 192.168.100.11/24 dev eth0 && ip link set eth0 up
ovs-vsctl set bridge br0 protocols=OpenFlow13 other-config:datapath-id=0000000000000001
ovs-vsctl set-controller br0 tcp:192.168.100.10:6633
for p in eth1 eth2 eth3; do ovs-vsctl --may-exist add-port br0 $p && ip link set $p up; done
```

**Por qué así:**
- Los puertos del anillo (`eth2`, `eth3`) se mantienen apagados hasta que el controlador esté conectado y el
  modo de falla va en `secure`. Si no, el anillo sin reglas genera una **tormenta de difusión** y se cuelga
  todo.
- `simple_switch_stp_13` se modificó para **ignorar las tramas LLDP** (`ethertype 0x88cc`) en `packet_in`.
  Con `--observe-links` el controlador las reenviaba en bucle. El cambio es un `return` temprano en el manejador
  de `packet_in` cuando `eth.ethertype == ether_types.ETH_TYPE_LLDP`.
- Ejercicio 1: se comprueba el grafo web, que un puerto quede en `BLOCK` (el que rompe el bucle), el ping
  entre PCs y los flujos instalados (`ovs-ofctl -O OpenFlow13 dump-flows br0`).
- Ejercicio 2: ping continuo de PC1 a SRV-DB y `ip link set eth3 down` en OVS-1. Se pierden unos 15 segundos
  mientras STP recalcula (LISTEN, LEARN, FORWARD) y luego se recupera por la ruta alterna, con más latencia.
- El alumno dijo que esta práctica podía romperse después de entregada: la VM del controlador se reutilizó
  para SNMP (sección 6.2).

## 5. Práctica SNMP, Syslog y Zabbix (Empresa X)

**Objetivo:** monitorear dos routers con SNMPv2c, centralizar Syslog en Ubuntu, agregar los routers a Zabbix
con un ítem y un trigger propios para la WAN, y comprobar qué detecta cada herramienta al caer el enlace.

**Topología y direccionamiento:** `Ubuntu-NMS` (192.168.1.100) y `R1` en la LAN de oficina
(192.168.1.0/24) unidos por `SW1`; `R1 Gi3/0` (10.0.0.1/30) ↔ `R2 Gi3/0` (10.0.0.2/30); `R2 Fa0/0`
(192.168.2.1/24) con `SW2`, `PC1` (.10) y `PC2` (.11). Comunidad `EmpresaX_RO` (solo lectura).

**Decisiones y por qué:**
- **La VM Ubuntu se conecta directo a SW1**, sin nodo Cloud, porque así aparece en la imagen de topología
  del enunciado. La VM es un nodo VirtualBox de GNS3 con 2 adaptadores; el adaptador 2 queda como `enp0s8`.
- **El `ifIndex` de Gi3/0 es 2, no 6.** El enunciado supone 6; en este IOS Fa0/0 es 1 y Gi3/0 es 2. Con el
  índice 6 SNMP devuelve `No Such Instance` y el trigger nunca se dispararía. Siempre hacer
  `snmpwalk ... 1.3.6.1.2.1.2.2.1.2` y usar el índice real. OIDs de Gi3/0: `ifAdminStatus` `…2.2.1.7.2`,
  `ifOperStatus` `…2.2.1.8.2`, `ifInOctets` `…2.2.1.10.2`, `ifOutOctets` `…2.2.1.16.2`, y los de 64 bits
  `…31.1.1.1.6.2` y `…31.1.1.1.10.2`.
- **Zabbix 6.0 LTS y no 7.0**, porque la VM disponible era Ubuntu 20.04 y 7.0 no publica paquetes de
  servidor para esa versión. Con Ubuntu 22.04 o superior sí se puede seguir el enunciado con 7.0. En 6.0 los
  menús cambian (`Configuration` en lugar de `Data collection`), y eso se indica en el reporte.
- **Wireshark se sustituyó por `tcpdump`** en Ubuntu para mostrar GetRequest/GetResponse en UDP 161. El
  alumno lo aceptó explícitamente. Si en otra PC se puede capturar en GNS3 el enlace R1 Fa0/0 ↔ SW1 con
  Wireshark, es la opción que pide el enunciado.

**Configuración de los routers** (R1; en R2 cambian IPs y ubicación):

```
configure terminal
 snmp-server community EmpresaX_RO RO
 snmp-server location Oficina_CDMX
 snmp-server contact Equipo_Redes3
 logging host 192.168.1.100
 logging trap informational
 logging source-interface FastEthernet0/0
end
write memory
```

**Syslog en Ubuntu** (`/etc/rsyslog.d/10-empresa-x.conf`):

```
module(load="imudp")
input(type="imudp" port="514")

if ($fromhost-ip == "192.168.1.1" or $fromhost-ip == "192.168.2.1") then {
    action(type="omfile" file="/var/log/empresa-x-cisco.log")
    stop
}
```

**Zabbix:** hosts `R1-Oficina-CDMX` (192.168.1.1) y `R2-Sucursal` (192.168.2.1), interfaz SNMPv2, comunidad
`EmpresaX_RO`, plantilla `Cisco IOS by SNMP`, grupo `Network devices`. Ítem propio en R1:

```
Nombre:  WAN Gi3/0 hacia R2: Operational status
Tipo:    SNMP agent
Clave:   wan.gi3.operstatus
OID:     1.3.6.1.2.1.2.2.1.8.2
Tipo de dato: Numeric (unsigned)
Intervalo: 10s
Trigger: last(/R1-Oficina-CDMX/wan.gi3.operstatus)=2     severidad High
```

Las métricas por interfaz (tráfico, velocidad) llegan por **descubrimiento automático (LLD)**, que corre
cada hora. Para ver Gi3/0 y Fa0/0 de inmediato se usa **Execute now** en las reglas de descubrimiento (o
`task.create` por API con `type: 6`). Los ítems de bits recibidos/enviados tardan dos lecturas en mostrar
valor, porque son tasas de cambio.

**Simulación de falla (Parte 4):** `shutdown` en `Gi3/0` de R1, sin `write memory`. Se observan en orden:
ping con `Destination Host Unreachable`, Syslog (`%LINK-5-CHANGED ... administratively down`,
`%LINEPROTO-5-UPDOWN ... down`), SNMP con ifAdminStatus e ifOperStatus en 2, y en Zabbix la alerta High
`WAN Gi3/0 hacia R2 está DOWN` junto con la automática `Link down`. Luego `no shutdown` y se verifica la
recuperación completa hasta que Zabbix marque RESOLVED.

## 6. Cómo armar las VMs desde cero

Si la otra PC no tiene las VMs, hay que construirlas. Ambas son Ubuntu en VirtualBox. Se recomienda
**Ubuntu 22.04 Server o Desktop** para poder usar Zabbix 7.0 como pide el enunciado; las instrucciones
indican dónde cambia si se usa 20.04 (lo que se usó aquí).

### 6.1 VM del controlador Ryu (práctica SDN)

1. Crear la VM en VirtualBox: 2 CPU, 2 GB de RAM, 20 GB de disco, Ubuntu. Adaptador 1 en NAT (Internet para
   instalar) y adaptador 2 libre para GNS3.
2. Instalar el sistema con un usuario de laboratorio.
3. **Instalar todo mientras hay Internet**, arrancando la VM desde VirtualBox. Ejecutar los comandos de Ryu
   de la sección 4 y verificar `ryu-manager --version`.
4. Apagar la VM. En GNS3 agregarla como VirtualBox VM template con 2 adaptadores, y marcar **"Use any
   adapter"**.
5. Conectarla a `Switch1` por el adaptador 2. Dentro de la VM la interfaz de laboratorio será `enp0s8`.
   Asignar `192.168.100.10/24` (ver la configuración de red en 6.2, cambiando IP).

### 6.2 VM Ubuntu-NMS (práctica SNMP)

En este laboratorio Ubuntu-NMS es la **misma VM de Ryu renombrada** (VirtualBox: Máquina → Renombrar). Esto
es válido porque la práctica SDN ya estaba entregada. Si se parte de una VM nueva, los pasos son los mismos.

**Paso 1. Instalar paquetes con Internet** (VM arrancada desde VirtualBox, adaptador 1 en NAT). Cuando la VM
se inicia desde GNS3, el adaptador 1 pasa a "Generic" sin cable y **la VM pierde Internet**; por eso todo se
instala antes.

```
sudo apt update
sudo apt install -y snmp rsyslog tcpdump postgresql apache2
```

**Paso 2. Zabbix.** Para Ubuntu 22.04 con Zabbix 7.0 seguir el Anexo A del enunciado. Para Ubuntu 20.04 con
Zabbix 6.0:

```
wget https://repo.zabbix.com/zabbix/6.0/ubuntu/pool/main/z/zabbix-release/zabbix-release_latest_6.0+ubuntu20.04_all.deb
sudo dpkg -i zabbix-release_latest_6.0+ubuntu20.04_all.deb
sudo apt update
sudo apt install -y zabbix-server-pgsql zabbix-frontend-php php7.4-pgsql zabbix-apache-conf zabbix-sql-scripts zabbix-agent
```

Si `dpkg` pregunta por un archivo de configuración existente, conservar la versión nueva
(`-o Dpkg::Options::=--force-confnew`) y ejecutar con `< /dev/null` para evitar el prompt.

**Paso 3. Base de datos.**

```
sudo -u postgres createuser zabbix
sudo -u postgres psql -c "ALTER ROLE zabbix WITH PASSWORD '<DB_PASS>'"
sudo -u postgres createdb -O zabbix zabbix
zcat /usr/share/zabbix-sql-scripts/postgresql/server.sql.gz | PGPASSWORD='<DB_PASS>' psql -h localhost -U zabbix zabbix
```

**Paso 4. Servidor.** En `/etc/zabbix/zabbix_server.conf`: `DBName=zabbix`, `DBUser=zabbix`,
`DBPassword=<DB_PASS>`. **En Ubuntu 20.04 PostgreSQL es la 12 y Zabbix 6.0.49 se niega a arrancar con ella**:
agregar `AllowUnsupportedDBVersions=1`. En `/etc/zabbix/apache.conf` poner
`php_value date.timezone America/Mexico_City`.

```
sudo systemctl enable --now postgresql zabbix-server zabbix-agent apache2
```

Entrar a `http://<ip-de-la-vm>/zabbix` y seguir el asistente (PostgreSQL, host `localhost`, base `zabbix`,
usuario `zabbix`, nombre del servidor `Empresa X - NMS`). Usuario inicial `Admin`, contraseña `zabbix`
(cambiarla si la VM sale del laboratorio).

**Paso 5. Syslog.** Crear `/etc/rsyslog.d/10-empresa-x.conf` con el contenido de la sección 5 y preparar el
archivo con el **dueño correcto**:

```
sudo touch /var/log/empresa-x-cisco.log
sudo chown syslog:adm /var/log/empresa-x-cisco.log
sudo chmod 640 /var/log/empresa-x-cisco.log
sudo systemctl restart rsyslog
ss -ulnp | grep :514
```

Si el archivo lo crea `root` (por ejemplo con `truncate` como root), rsyslog corre como `syslog` y no puede
escribir: la acción `omfile` queda suspendida y el log está vacío aunque los paquetes lleguen.

**Paso 6. Red de laboratorio.** Con NetworkManager:

```
sudo nmcli connection add type ethernet ifname enp0s8 con-name EmpresaX-GNS3 ipv4.method manual ipv4.addresses 192.168.1.100/24 ipv4.never-default yes ipv4.routes "192.168.2.0/24 192.168.1.1,10.0.0.0/30 192.168.1.1"
sudo nmcli connection up EmpresaX-GNS3
```

Con Ubuntu Server y netplan, el equivalente es una interfaz `enp0s8` con `addresses: [192.168.1.100/24]`,
sin `gateway4`, y `routes` hacia `192.168.2.0/24` y `10.0.0.0/30` vía `192.168.1.1`. La ruta por defecto no
se toca para no romper el acceso a Internet del adaptador NAT. El nombre `enp0s8` puede variar: se
confirma con `ip -br link`.

**Paso 7. Apagado limpio antes de GNS3.** Una VM iniciada por `VBoxManage startvm` o desde VirtualBox no la
puede iniciar GNS3 (error `not powered off, current state is 'running'`). Se apaga antes
(`systemctl stop zabbix-server; sync; poweroff`).

Para ahorrar RAM en una VM de 2 GB conviene detener `gdm3` si es un Ubuntu Desktop.

**Después de reiniciar la VM:** comprobar que `postgresql` y `zabbix-server` estén activos
(`systemctl is-active postgresql zabbix-server apache2 rsyslog`); alguna vez quedaron inactivos y hubo que
arrancarlos a mano.

### 6.3 GNS3 en la PC nueva

- GNS3 2.2.x con la imagen de dynamips `c7200-a3jk9s-mz.124-25g` para los routers de SNMP (slot 0
  `C7200-IO-FE`, slot 3 `PA-GE` para Gi3/0).
- Hacer el **Idle-PC finder** en cada router. Sin Idle-PC cada c7200 consume una CPU completa y el servidor de
  GNS3 se queda sin recursos.
- La GNS3 VM solo hace falta para SDN (contenedores Docker). Para SNMP y NAT-PAT no se necesita y se deja
  apagada para ahorrar RAM.

## 7. Trampas conocidas

- **GNS3 se cerró varias veces durante la práctica SNMP** (Windows registró `Application Hang` de `gns3.exe`
  esperando a `gns3server.exe`, y el servidor recibió `SIGBREAK`). Mitigaciones: Idle-PC en los routers,
  no tener VMs colgadas, no automatizar ventanas (enfocar, capturar y cerrar ventanas de PowerShell desde el
  script coincidió con los cierres, aunque no se pudo probar que fuera la causa) y no lanzar muchas sesiones
  de `guestcontrol` a la vez.
- **`VBoxManage guestcontrol` se atasca** cuando la VM está sobrecargada o colgada en el arranque (pantalla
  "Starting Hostname Service"). Se arregla con `controlvm <vm> reset` o matando el proceso huérfano de esa VM,
  y matando los `VBoxManage.exe` pendientes. **No matar todos los `VBoxHeadless`**: se caen todas las VMs.
  Siempre pasar `--timeout` a `run`, y para procesos largos usar `start` (sin esperar) y consultar un archivo
  bandera.
- **No ejecutar Firefox en un `guestcontrol run` que espera**: cuelga la sesión.
- **La consola Telnet de dynamips reenvía el historial** al reconectar. Al procesar la salida hay que
  quedarse con lo posterior al último `enable`.
- **Los routers piden `enable`** antes de `show running-config` y de los comandos de configuración.
- **El eco de Telnet pega palabras** cuando un mensaje del router llega a media escritura
  (`administratively downend`). El contenido es real; es un defecto cosmético de la captura.
- **El reloj de los routers dynamips se atrasa** respecto al de las VMs cuando la PC está cargada. No afecta
  a Zabbix. No va en el reporte.
- **Los ejemplos de VPCS** no aceptan todos los parámetros de un ping normal; usar `-c`, `-P`, `-s`, `-p`.
- **La API de GNS3 devuelve 401**: está protegida con la cuenta del alumno y no se debe usar. Todo se hace por
  consola.
- **La API de Zabbix 6.0** autentica con `"auth": "<token>"` en el cuerpo JSON, no con encabezado `Bearer`
  (eso es de 7.0). Un grupo de hosts que no existe hay que crearlo antes.
- **`lstlisting` de LaTeX no acepta caracteres no ASCII** (por ejemplo `ó`). En los bloques de código se
  escribe sin tildes.

## 8. Cómo se obtuvo la evidencia

Toda la evidencia es salida real de los equipos. Se usan tres canales.

**1. Consolas Telnet de GNS3 (routers y VPCS).** Ejecutor base en PowerShell:

```powershell
function Invoke-Tn {
  param([string]$HostName,[int]$Port,[string[]]$Cmds,[int]$Wait=700)
  $c = New-Object System.Net.Sockets.TcpClient
  $c.Connect($HostName,$Port)
  $s = $c.GetStream()
  $buf = New-Object byte[] 65536
  $out = ""
  function Read-TnData {
    $o = ""
    $n = 0
    while ($s.DataAvailable -and $n -lt 400) {
      $k = $s.Read($buf,0,$buf.Length)
      $o += [Text.Encoding]::ASCII.GetString($buf,0,$k)
      $n++
      Start-Sleep -Milliseconds 40
    }
    ($o -replace '[^\x09\x0A\x0D\x20-\x7E]','') -replace "`r`n","`n" -replace "`r","`n"
  }
  Start-Sleep -Milliseconds 400
  $b = [Text.Encoding]::ASCII.GetBytes("`r`n")
  $s.Write($b,0,$b.Length)
  Start-Sleep -Milliseconds 800
  $out += Read-TnData
  foreach ($cmd in $Cmds) {
    $b = [Text.Encoding]::ASCII.GetBytes($cmd + "`r`n")
    $s.Write($b,0,$b.Length)
    Start-Sleep -Milliseconds $Wait
    $out += Read-TnData
  }
  Start-Sleep -Milliseconds 500
  $out += Read-TnData
  $c.Close()
  $out
}
```

Uso: `Invoke-Tn -HostName 127.0.0.1 -Port 5001 -Cmds @('enable','show ip interface brief') -Wait 1500`. Dar
tiempo suficiente (`-Wait`) a los comandos lentos como `ping` de VPCS.

**2. Terminal de la VM Ubuntu.** Se copia un script a la VM con `VBoxManage guestcontrol <vm> copyto` y se
ejecuta con `run --exe /bin/bash --wait-stdout --wait-stderr --timeout <ms> -- /root/script.sh`. Cada comando
se imprime antes con el prompt (`root@nms:~# comando`) para que la captura se vea como una terminal.

**3. Imagen de cada captura.** Se **dibuja el texto real en una imagen PNG** con `System.Drawing` (fuente
Consolas sobre fondo oscuro y una barra de título), en lugar de fotografiar una ventana. Se eligió así porque
abrir, enfocar y cerrar ventanas coincidió con los cierres de GNS3. En el reporte se dice que las capturas
son el texto real de la consola en imagen.

**Capturas de la web de Zabbix.** Se usó Firefox sin ventana dentro de la VM:

```
firefox --headless --window-size 1500,900 --screenshot salida.png "<url>"
```

La web exige sesión. Para el laboratorio se habilitó **temporalmente** autenticación HTTP en Zabbix con un
encabezado `Authorization` fijo en Apache y la página `index_http.php`. Se añadió un `<img>` oculto cuyo
servidor tarda unos segundos para que Firefox espere a que la página termine de cargar por AJAX antes de
capturar. **Todo eso se revirtió al terminar**: `authentication.update` con `http_auth_enabled: 0`, se
borraron la configuración de Apache y el archivo de contraseñas, y se comprobó que el inicio de sesión normal
sigue funcionando. Cualquier cambio de seguridad hecho solo para facilitar capturas debe revertirse y
verificarse.

## 9. El reporte en LaTeX

- Plantilla: `Primer parcial/Practicas/Practica SDN/reporte/Practica-SDN.tex` (la de SNMP la sigue). Clase
  `article` a 10 pt, A4, márgenes de 2 cm, `babel` en español, colores IPN `(0.5, 0, 0.13)` y ESCOM
  `(0, 0.5, 1)`.
- Portada: IPN, ESCOM, nombre de la materia, título de la práctica, profesor, **tres alumnos sin boleta**,
  grupo y fecha.
- Secciones: Objetivo, Topología (con la imagen del enunciado y una tabla de direccionamiento), Desarrollo,
  Evidencias, Conclusiones.
- Macro de imagen `\captura{archivo.png}{ancho}`: muestra un recuadro "Captura pendiente" si falta la imagen,
  y así el documento siempre compila.
- Las imágenes van en `reporte/imagenes/`, numeradas por orden (`01_...`, `02_...`).
- Compilar **dos veces** con `pdflatex` (en esta PC: MiKTeX,
  `C:\Users\Samsung\AppData\Local\Programs\MiKTeX\miktex\bin\x64\pdflatex.exe`) y borrar `.aux`, `.log` y
  `.out`. Verificar que no quede ninguna "Captura pendiente".
- Se revisa visualmente el PDF (`pdftoppm -png`) antes de entregar.
- El PDF del enunciado se copia junto al `.gns3` del proyecto y también junto al reporte.

## 10. Lista de verificación antes de dar una práctica por terminada

- [ ] Se leyó el enunciado completo y se anotaron las diferencias con el entorno real.
- [ ] Cada paso se verificó con salida real antes de continuar.
- [ ] Las evidencias mínimas que lista el enunciado para cada parte existen en el reporte.
- [ ] Cualquier cambio temporal (autenticación, configuración de Apache, usuarios de prueba) se revirtió.
- [ ] Los routers quedaron en el estado esperado (por ejemplo, sin `write memory` después de la falla).
- [ ] El PDF compila a dos pasadas, sin capturas pendientes, y se revisó visualmente.
- [ ] El PDF del enunciado está junto al proyecto de GNS3.
- [ ] Se dijo claramente qué no coincide con el enunciado y por qué.
- [ ] Se listaron los archivos creados, modificados y eliminados.
- [ ] No se hizo commit ni push sin que el alumno lo pidiera, y el mensaje de commit no menciona a Claude ni
      a IA.
