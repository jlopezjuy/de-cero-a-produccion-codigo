import 'package:material_ui/material_ui.dart';

import '../../domain/models/booking.dart';
import '../../domain/models/company.dart';
import '../../utils/company_clock.dart';
import '../../utils/result.dart';
import '../core/format.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'bookings_viewmodel.dart';

/// CU5: my bookings, with the option to cancel the ones still to come. CU4 starts from the "Reservar" button.
class BookingsScreen extends StatelessWidget {
  const BookingsScreen({super.key, required this.viewModel, required this.company, required this.clock, required this.onBook, required this.onSignOut});

  final BookingsViewModel viewModel;
  final Company company;
  final CompanyClock clock;
  final VoidCallback onBook;
  final VoidCallback onSignOut;

  Future<void> _confirmCancel(BuildContext context, Booking booking) async {
    final yes = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('¿Cancelás esta reserva?'),
        content: Text('${booking.serviceName} · ${dayLabel(clock, booking.startAt)}, ${timeLabel(clock, booking.startAt)}'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('No, mantenerla')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Sí, cancelar')),
        ],
      ),
    );
    if (yes == true) await viewModel.cancel.execute(booking);
  }

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.surface,
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [Text('Mis reservas', style: text.titleMedium), Text(company.name, style: text.bodySmall)],
        ),
        actions: [IconButton(tooltip: 'Salir', icon: const Icon(Icons.logout), onPressed: onSignOut)],
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(padding: const EdgeInsets.all(16), child: FilledButton(onPressed: onBook, child: const Text('Reservar'))),
      ),
      body: ListenableBuilder(
        listenable: Listenable.merge([viewModel, viewModel.load, viewModel.cancel]),
        builder: (context, _) {
          final load = viewModel.load;
          if (load.running && load.result == null && viewModel.upcoming.isEmpty && viewModel.past.isEmpty) {
            return const Center(child: CircularProgressIndicator());
          }
          if (load.result is Error) {
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(messageFor((load.result as Error).error), textAlign: TextAlign.center),
                    const SizedBox(height: 12),
                    OutlinedButton(onPressed: load.execute, child: const Text('Reintentar')),
                  ],
                ),
              ),
            );
          }
          final upcoming = viewModel.upcoming;
          final past = viewModel.past;
          final cancelError = viewModel.cancel.result is Error ? (viewModel.cancel.result as Error).error : null;
          return RefreshIndicator(
            onRefresh: load.execute,
            child: ListView(
              padding: const EdgeInsets.all(16),
              children: [
                if (cancelError != null) ...[
                  Semantics(liveRegion: true, child: Text(messageFor(cancelError), style: text.bodyMedium!.copyWith(color: AppColors.danger))),
                  const SizedBox(height: 12),
                ],
                if (upcoming.isEmpty)
                  Padding(padding: const EdgeInsets.symmetric(vertical: 24), child: Center(child: Text('No tenés reservas próximas.', style: text.bodyMedium)))
                else ...[
                  Text('Próximas', style: text.titleMedium),
                  const SizedBox(height: 8),
                  for (final b in upcoming) _BookingCard(booking: b, clock: clock, onCancel: () => _confirmCancel(context, b), cancelling: viewModel.cancel.running),
                ],
                if (past.isNotEmpty) ...[
                  const SizedBox(height: 16),
                  Text('Anteriores', style: text.titleMedium),
                  const SizedBox(height: 8),
                  for (final b in past) _BookingCard(booking: b, clock: clock),
                ],
              ],
            ),
          );
        },
      ),
    );
  }
}

class _BookingCard extends StatelessWidget {
  const _BookingCard({required this.booking, required this.clock, this.onCancel, this.cancelling = false});

  final Booking booking;
  final CompanyClock clock;
  final VoidCallback? onCancel;
  final bool cancelling;

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    final style = Theme.of(context).extension<BookingColors>()!.byStatus[booking.status]!;
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(child: Text(booking.serviceName, style: text.titleMedium)),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(color: style.background, borderRadius: BorderRadius.circular(999)),
                  child: Text(style.label, style: text.bodySmall!.copyWith(color: style.foreground, fontWeight: FontWeight.w700)),
                ),
              ],
            ),
            const SizedBox(height: 6),
            Text('${dayLabel(clock, booking.startAt)} · ${timeLabel(clock, booking.startAt)}', style: text.bodyMedium),
            Text([booking.professionalName, if (booking.branchName != null) booking.branchName!].join(' · '), style: text.bodySmall),
            if (onCancel != null) ...[
              const SizedBox(height: 8),
              Align(alignment: Alignment.centerRight, child: TextButton(onPressed: cancelling ? null : onCancel, child: const Text('Cancelar reserva'))),
            ],
          ],
        ),
      ),
    );
  }
}
