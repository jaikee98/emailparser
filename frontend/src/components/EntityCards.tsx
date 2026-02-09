const entities = [
  {
    name: 'Retail Customer',
    example: 'John Doe (end-user)',
    description: 'Books airline ticket & hotel via TravelMania',
    color: 'bg-blue-50 border-blue-200',
    iconBg: 'bg-blue-100 text-blue-700',
    icon: '👤',
  },
  {
    name: 'B2B Customer',
    example: 'TravelMania Inc.',
    description: 'Travel agency processing payments',
    color: 'bg-purple-50 border-purple-200',
    iconBg: 'bg-purple-100 text-purple-700',
    icon: '🏢',
  },
  {
    name: 'Service Providers',
    example: 'ABZ Airways, XYZ Hotels',
    description: 'Suppliers receiving virtual card payments',
    color: 'bg-green-50 border-green-200',
    iconBg: 'bg-green-100 text-green-700',
    icon: '✈️',
  },
  {
    name: 'Network',
    example: 'Mastercard',
    description: 'Generates VCN via In Control platform and emails to supplier',
    color: 'bg-orange-50 border-orange-200',
    iconBg: 'bg-orange-100 text-orange-700',
    icon: '💳',
  },
  {
    name: 'Issuer Bank',
    example: 'ABC Credit Union',
    description: 'Approves and authorizes VCN transactions',
    color: 'bg-red-50 border-red-200',
    iconBg: 'bg-red-100 text-red-700',
    icon: '🏦',
  },
];

export default function EntityCards() {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
      {entities.map((entity) => (
        <div
          key={entity.name}
          className={`rounded-lg border-2 p-4 ${entity.color} transition-shadow hover:shadow-md`}
        >
          <div className="flex items-center gap-2 mb-2">
            <span className={`w-8 h-8 rounded-full flex items-center justify-center text-lg ${entity.iconBg}`}>
              {entity.icon}
            </span>
            <h3 className="font-semibold text-sm text-gray-800">{entity.name}</h3>
          </div>
          <p className="text-xs font-medium text-gray-700">{entity.example}</p>
          <p className="text-xs text-gray-500 mt-1">{entity.description}</p>
        </div>
      ))}
    </div>
  );
}
