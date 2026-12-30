package application;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;

import application.jaxb.WorkingLog;

/** Loads and saves the working log (working.xml). */
public class WorkingLogRepository {

	private static final Logger LOG = Logger.getLogger(WorkingLogRepository.class.getName());

	private final Path file;
	private final JAXBContext context;

	public WorkingLogRepository(Path file) {
		this.file = file;
		try {
			this.context = JAXBContext.newInstance(WorkingLog.class);
		} catch (JAXBException e) {
			throw new IllegalStateException(e);
		}
	}

	public Path getFile() {
		return file;
	}

	/**
	 * Returns the stored log, or an empty one if the file does not exist. An
	 * unreadable file is moved aside (.corrupt) so a later save can't destroy it.
	 */
	public synchronized WorkingLog load() {
		if (!Files.exists(file)) {
			return new WorkingLog();
		}
		try {
			WorkingLog wl = (WorkingLog) context.createUnmarshaller().unmarshal(file.toFile());
			return wl == null ? new WorkingLog() : wl;
		} catch (JAXBException | RuntimeException e) {
			LOG.log(Level.SEVERE, "Cannot read " + file + "; keeping a backup and starting empty", e);
			try {
				Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt"),
						StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException io) {
				LOG.log(Level.SEVERE, "Cannot back up corrupt file", io);
			}
			return new WorkingLog();
		}
	}

	/** Writes to a temp file then moves it over the target, so a crash never leaves a half-written file. */
	public synchronized boolean save(WorkingLog workingLog) {
		Path abs = file.toAbsolutePath();
		Path tmp = null;
		try {
			tmp = Files.createTempFile(abs.getParent(), abs.getFileName().toString(), ".tmp");
			Marshaller m = context.createMarshaller();
			m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
			m.marshal(workingLog, tmp.toFile());
			try {
				Files.move(tmp, abs, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, abs, StandardCopyOption.REPLACE_EXISTING);
			}
			return true;
		} catch (JAXBException | IOException e) {
			LOG.log(Level.SEVERE, "Cannot save " + file, e);
			if (tmp != null) {
				try {
					Files.deleteIfExists(tmp);
				} catch (IOException ignored) {
				}
			}
			return false;
		}
	}
}
