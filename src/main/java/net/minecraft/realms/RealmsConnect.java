package net.minecraft.realms;

import java.net.InetAddress;
import java.net.UnknownHostException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.handler.ClientLoginNetworkHandler;
import net.minecraft.network.Connection;
import net.minecraft.network.NetworkProtocol;
import net.minecraft.network.packet.c2s.handshake.HandshakeC2SPacket;
import net.minecraft.network.packet.c2s.login.HelloC2SPacket;
import net.minecraft.text.TranslatableText;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class RealmsConnect {
    private static final Logger LOGGER = LogManager.getLogger();
    private final RealmsScreen parent;
    private volatile boolean shouldStop = false;
    private Connection connection;

    public RealmsConnect(RealmsScreen parent) {
        this.parent = parent;
    }

    public void connect(String address, int port) {
        Realms.setConnectedToRealms(true);
        (new Thread("Realms-connect-task") {
                @Override
                public void run() {
                    InetAddress inetAddress = null;

                    try {
                        inetAddress = InetAddress.getByName(address);
                        if (RealmsConnect.this.shouldStop) {
                            return;
                        }

                        RealmsConnect.this.connection = Connection.connect(inetAddress, port, Minecraft.getInstance().options.shouldUseNativeTransport());
                        if (RealmsConnect.this.shouldStop) {
                            return;
                        }

                        RealmsConnect.this.connection
                            .setListener(
                                new ClientLoginNetworkHandler(RealmsConnect.this.connection, Minecraft.getInstance(), RealmsConnect.this.parent.getWrapped())
                            );
                        if (RealmsConnect.this.shouldStop) {
                            return;
                        }

                        RealmsConnect.this.connection.send(new HandshakeC2SPacket(47, address, port, NetworkProtocol.LOGIN));
                        if (RealmsConnect.this.shouldStop) {
                            return;
                        }

                        RealmsConnect.this.connection.send(new HelloC2SPacket(Minecraft.getInstance().getSession().getProfile()));
                    } catch (UnknownHostException unknownHostException) {
                        Realms.removeServerPack();
                        if (RealmsConnect.this.shouldStop) {
                            return;
                        }

                        RealmsConnect.LOGGER.error("Couldn't connect to world", unknownHostException);
                        Minecraft.getInstance().getResourcePacks().removeServerPack();
                        Realms.setScreen(
                            new DisconnectedRealmsScreen(
                                RealmsConnect.this.parent, "connect.failed", new TranslatableText("disconnect.genericReason", "Unknown host '" + address + "'")
                            )
                        );
                    } catch (Exception exception) {
                        Realms.removeServerPack();
                        if (RealmsConnect.this.shouldStop) {
                            return;
                        }

                        RealmsConnect.LOGGER.error("Couldn't connect to world", exception);
                        String string = exception.toString();
                        if (inetAddress != null) {
                            String string2 = inetAddress.toString() + ":" + port;
                            string = string.replaceAll(string2, "");
                        }

                        Realms.setScreen(
                            new DisconnectedRealmsScreen(RealmsConnect.this.parent, "connect.failed", new TranslatableText("disconnect.genericReason", string))
                        );
                    }
                }
            })
            .start();
    }

    public void disconnect() {
        this.shouldStop = true;
    }

    public void tick() {
        if (this.connection != null) {
            if (this.connection.isConnected()) {
                this.connection.tick();
            } else {
                this.connection.handleDisconnection();
            }
        }
    }
}
