import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const SahifahApp());
}

class SahifahApp extends StatelessWidget {
  const SahifahApp({super.key});

  @override
  Widget build(BuildContext context) {
    return const MaterialApp(
      debugShowCheckedModeBanner: false,
      title: 'صَحِيفَة',
      home: SahifahWebViewPage(),
    );
  }
}

class SahifahWebViewPage extends StatefulWidget {
  const SahifahWebViewPage({super.key});

  @override
  State<SahifahWebViewPage> createState() => _SahifahWebViewPageState();
}

class _SahifahWebViewPageState extends State<SahifahWebViewPage> {
  static const _channel = MethodChannel('ws.ct.sahifah/app');

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) async {
        if (didPop) return;
        final handled = await _channel.invokeMethod<bool>('onBackPressed') ?? false;
        if (!handled && context.mounted) {
          SystemNavigator.pop();
        }
      },
      child: const Scaffold(
        backgroundColor: Colors.black,
        body: SafeArea(
          child: AndroidView(
            viewType: 'sahifah_webview',
          ),
        ),
      ),
    );
  }
}
