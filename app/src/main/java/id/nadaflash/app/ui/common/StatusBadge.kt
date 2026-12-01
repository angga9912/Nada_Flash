package id.nadaflash.app.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.nadaflash.app.domain.model.ServiceStatus

/** Lencana kecil berwarna untuk status service (dipakai di daftar dan detail). */
@Composable
fun StatusBadge(status: ServiceStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        ServiceStatus.RECEIVED,
        ServiceStatus.DIAGNOSING -> scheme.secondaryContainer to scheme.onSecondaryContainer

        ServiceStatus.WAITING_CONFIRMATION,
        ServiceStatus.WAITING_PARTS -> scheme.tertiaryContainer to scheme.onTertiaryContainer

        ServiceStatus.IN_PROGRESS -> scheme.primaryContainer to scheme.onPrimaryContainer
        ServiceStatus.DONE -> scheme.primary to scheme.onPrimary
        ServiceStatus.PICKED_UP -> scheme.surfaceVariant to scheme.onSurfaceVariant
        ServiceStatus.CANCELLED -> scheme.errorContainer to scheme.onErrorContainer
    }
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
